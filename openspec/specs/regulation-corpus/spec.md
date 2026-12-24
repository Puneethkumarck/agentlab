# regulation-corpus Specification

## Purpose

Which acts the regulation assistant holds, how an official file becomes provisions with addresses, when they are stored, and how a caller sees what is held.

## Requirements

### Requirement: Acts are official files, kept unchanged
The regulation assistant SHALL read its acts from a folder (`regulation.corpus.directory`) that holds a manifest and one file for each act. The manifest SHALL give each act a key, a short name, a title, an official identifier, a version date, an origin URL, a licence, whether it is local, and the file's SHA-256. The agent SHALL never write to the folder. The start SHALL fail, naming the file, when the file of an act that is not local is missing, or when a file's SHA-256 differs from the manifest's. A local act has its file in a folder of its own and may be missing ("An act can be held on one machine only").

#### Scenario: MiCA in the default folder
- **WHEN** the default folder is read
- **THEN** it holds MiCA (CELEX 02023R1114-20240109), version 2024-01-09, licensed CC BY 4.0, and the file's SHA-256 is the manifest's

#### Scenario: File changed by a byte
- **WHEN** an act's file differs from the manifest's SHA-256
- **THEN** the agent does not start, and the message names the file

### Requirement: An act becomes provisions
Every article, numbered paragraph and labelled point of a consolidated EU act SHALL become a provision with an address that is unique in the corpus, its kind, the title of its article, its text and its parent. An unnumbered paragraph after a numbered one SHALL belong to the numbered one. Points of an article without numbered paragraphs SHALL belong to the article. A provision's text SHALL hold its points' text, and SHALL leave out footnote marks and version markers.

#### Scenario: Paragraph with points
- **WHEN** MiCA is read
- **THEN** `mica:36(1)` holds its first sentence, the unnumbered sentence after it and points (a) and (b), and `mica:36(1)(a)` is a provision with `mica:36(1)` as its parent

#### Scenario: Definition
- **WHEN** MiCA is read
- **THEN** each definition is a provision of its own, such as `mica:3(1)(7)` for "e-money token"

#### Scenario: Nested point
- **WHEN** MiCA is read
- **THEN** `mica:17(1)(b)(ii)` is a provision, and its text holds both of its dash items

#### Scenario: Quoted amendment
- **WHEN** MiCA is read
- **THEN** the points that Articles 146 and 147 add to other laws are text of those articles and not provisions

### Requirement: A file that cannot be read whole is refused
Reading an act SHALL fail, naming the act and the place, when it finds no article, an article without a number or a title, two provisions with one address, a provision without text, or text that would be in no provision.

#### Scenario: Same paragraph twice
- **WHEN** a file has two paragraphs numbered 1 in one article
- **THEN** reading fails and names the address

#### Scenario: Text would be lost
- **WHEN** an article has text or a paragraph number where the parser does not expect it
- **THEN** reading fails and names the article

### Requirement: The corpus is stored once and kept current
At startup, before it reports ready, the agent SHALL store the acts in its own Postgres schema when the stored corpus differs from the folder's files, manifest, the parser's version, the embedding model or the way provisions are split for search, replacing the old one in one transaction. When nothing differs it SHALL leave the tables alone. Agents that start together SHALL store it once. A failure SHALL leave the earlier corpus in place.

#### Scenario: Second start
- **WHEN** the agent starts again with the same corpus
- **THEN** nothing is stored

#### Scenario: Act replaced
- **WHEN** the agent starts with another version of an act
- **THEN** only the new version's provisions are stored

#### Scenario: Two at once
- **WHEN** two agents load the same new corpus at the same time
- **THEN** one stores it, and the other finds it stored

#### Scenario: Loading fails halfway
- **WHEN** storing a new corpus fails
- **THEN** the earlier corpus is still complete

#### Scenario: Other embedding model
- **WHEN** the agent starts with another embedding model
- **THEN** the corpus is stored again with new vectors

### Requirement: The corpus holds the law's structure
The stored corpus SHALL hold, for each act, its titles and chapters with the articles in each, its references with where each one leads, and its defined terms. They SHALL be stored and replaced in the same transaction as the provisions. The parser's version SHALL change with this, so that a corpus stored before is replaced at the next start.

#### Scenario: Graph stored
- **WHEN** a corpus has been stored
- **THEN** the references, defined terms and divisions of each act can be read from the agent's schema

#### Scenario: Stored by an earlier parser
- **WHEN** the agent starts with a corpus that an earlier version of the parser stored
- **THEN** the corpus is stored again, now with references and defined terms

### Requirement: A caller sees which acts are held
Once the laws are stored, `GET /v1/acts` SHALL list each act held, in the manifest's order, with its key, short name, title, identifier, version date, origin, licence, number of provisions, jurisdiction, notice, missing amendments and whether it is held on this machine only. It SHALL also list each local act that is not held, with its key, short name, title, identifier, version date, origin, licence and jurisdiction. The list's own notice SHALL hold the notice of every act held, each once. A failure SHALL be an API error with an `AGL-REG` code.

#### Scenario: Acts listed
- **WHEN** a caller asks for the acts
- **THEN** the reply lists them with version date, number of provisions, jurisdiction, notice and missing amendments, and carries the notices of all of them, a repeated one once

#### Scenario: Database down
- **WHEN** Postgres cannot be reached
- **THEN** the reply is status 500 with `AGL-REG-0004` and no internal detail

#### Scenario: Local act held
- **WHEN** the file of a local act is present and matches
- **THEN** the act is listed and marked as local, and no committed act is

#### Scenario: Local act not present
- **WHEN** the file of a local act is missing
- **THEN** the act is not among those held, and the reply names it as not present, with its origin and licence

### Requirement: The e-money directive is held
The default corpus SHALL hold the consolidated Directive 2009/110/EC of 2018-01-13 (CELEX 02009L0110-20180113) with the key `emd`, as an official file read by the same parser as MiCA. No text of its articles SHALL be lost, and notes after the last article SHALL NOT become part of it.

#### Scenario: Both acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** MiCA and the E-Money Directive are both there, each with its version date and origin

#### Scenario: Definition numbered with a full stop
- **WHEN** the directive is read
- **THEN** `emd:2(2)` holds the definition of "electronic money"

#### Scenario: Last article
- **WHEN** the directive is read
- **THEN** `emd:24` is "This Directive is addressed to the Member States." and nothing else

### Requirement: The manifest names each act's format
The manifest SHALL give each act a format, one of a consolidated EU act, a US public law or a Japanese act in English. The format SHALL decide which parser and which reference reader read the act. The start SHALL fail when the format is missing or unknown. The version of each parser SHALL be part of what decides whether the stored corpus is current.

#### Scenario: Format missing
- **WHEN** an act in the manifest has no format
- **THEN** reading the corpus fails and names the manifest

#### Scenario: One parser changed
- **WHEN** the version of the parser for US public laws rises
- **THEN** a corpus stored before is stored again

### Requirement: A US public law becomes provisions
Every section, subsection, paragraph, subparagraph, clause, subclause and item of a US public law SHALL become a provision with its kind, the heading of its section, its text and its parent. Labels SHALL keep the case of their letters. Headings SHALL be part of the text; margin notes and page marks SHALL NOT. Levels inside a quoted amendment SHALL be text and not provisions.

#### Scenario: Deepest levels
- **WHEN** the GENIUS Act is read
- **THEN** `genius:4(a)(1)(A)(iii)(I)` is "with a remaining maturity of 93 days or less; or", a subclause below `genius:4(a)(1)(A)(iii)`

#### Scenario: Paragraph right below a section
- **WHEN** the GENIUS Act is read
- **THEN** `genius:2(22)` is a paragraph whose parent is `genius:2`

#### Scenario: Quoted amendment
- **WHEN** the GENIUS Act is read
- **THEN** the paragraph (40C) that § 11 adds to title 11 of the United States Code is text of the provision that adds it, and no provision has that label

### Requirement: A US file that cannot be read whole is refused
Reading a US public law SHALL fail, naming the act and the place, when it finds no section, a level without a number, a section without a heading, an address that differs from the file's identifier, two provisions with one address, or text that would be in no provision.

#### Scenario: Number and identifier differ
- **WHEN** a paragraph is numbered 2 and its identifier ends in 3
- **THEN** reading fails and names the paragraph

#### Scenario: Text would be lost
- **WHEN** a section has text where the parser does not expect it
- **THEN** reading fails and names the section

#### Scenario: Section inside a title
- **WHEN** a section stands inside a title or a chapter instead of directly in the act
- **THEN** the file is refused, because such an act would be held only in part

### Requirement: The GENIUS Act is held
The default corpus SHALL hold Public Law 119-27 of 2025-07-18 with the key `genius`, as the unchanged official XML from govinfo. Its jurisdiction SHALL be the United States, and its notice SHALL say that a US public law is held as enacted, without later amendments.

#### Scenario: Three acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** the first three are MiCA, the E-Money Directive and the GENIUS Act in this order, the first two of the European Union and the third of the United States, and the list's notice speaks of both EU and US texts

#### Scenario: Search limited to US law
- **WHEN** a caller searches with the acts limited to `genius`
- **THEN** every result is a provision of the GENIUS Act

### Requirement: Reads wait until the laws are stored
Until the agent reports ready, `POST /v1/searches` and `GET /v1/acts` SHALL be refused as a question is: with 503 `AGL-REG-0203`, the header `Retry-After: 5` and the message that the laws are still being loaded and to try again shortly. This SHALL also hold while a stored corpus is being replaced. A search with words or acts that `AGL-REG-0003` refuses SHALL still get its 400. An act that is not held SHALL get the 503, since that cannot be known yet. The refusal SHALL be logged as information, not as an error.

#### Scenario: First start
- **WHEN** a search or a request for the acts arrives while the database holds no laws yet
- **THEN** the reply is 503 `AGL-REG-0203` with `Retry-After: 5`

#### Scenario: Corpus being replaced
- **WHEN** the agent starts with other acts than the stored ones, and a search or a request for the acts arrives before they are stored
- **THEN** the reply is 503 `AGL-REG-0203`, and nothing of the earlier acts is returned

#### Scenario: Laws stored
- **WHEN** the same search and the same request are sent once the agent reports ready
- **THEN** the search finds provisions and the acts are listed

#### Scenario: Invalid search
- **WHEN** a search without words, or with more than the embedding model reads, arrives before the laws are stored
- **THEN** the reply is 400 `AGL-REG-0003`

### Requirement: Every act has a jurisdiction and a notice
The manifest SHALL give each act the jurisdiction whose law it is, a notice that says what legal standing its text has, and the later amendments its text lacks, which may be none. The start SHALL fail, naming the manifest, when one of the three is missing, or when the jurisdiction, the notice or an amendment is blank. MiCA and the E-Money Directive SHALL be of the European Union, with the notice that a consolidated text has no legal effect and that only the Official Journal is authentic.

#### Scenario: Jurisdiction, notice or missing amendments left out
- **WHEN** an act in the manifest lacks its jurisdiction, its notice or its missing amendments
- **THEN** reading the corpus fails and names the manifest

#### Scenario: Blank
- **WHEN** an act's jurisdiction or notice is blank
- **THEN** reading the corpus fails and names the manifest

#### Scenario: Corpus stored before
- **WHEN** the agent starts with a corpus stored without jurisdictions
- **THEN** the corpus is stored again, now with them

### Requirement: A Japanese act in English becomes provisions
Every article, paragraph, item and sub-item of a Japanese act in the Word file of the Ministry of Justice's translation site SHALL become a provision. The level SHALL come from the paragraph's style and the number from its text. An unnumbered first paragraph SHALL be paragraph 1. The title of an article SHALL be its caption, or without one the heading of the section or chapter it stands in. Chapters and sections SHALL be divisions. A table SHALL be kept whole in the text of the provision it stands in, one line for each row, and a cell that spans rows SHALL be repeated in each. The name of the act, its contents and its supplementary provisions SHALL NOT be held.

#### Scenario: Article with a number of two parts
- **WHEN** Japan's Payment Services Act is read
- **THEN** `psa:62-3` and `psa:63-9-2` are articles, and the pinpoint of `psa:62-3(1)` is "Payment Services Act Art. 62-3(1)"

#### Scenario: Article with one unnumbered paragraph
- **WHEN** Japan's Payment Services Act is read
- **THEN** the items of Article 4 are `psa:4(1)(i)` and those after it, and the text of `psa:4` shows no number (1)

#### Scenario: Table
- **WHEN** Japan's Payment Services Act is read
- **THEN** each of its five tables is in the text of one paragraph, with every row that has text, and each row under a cell that spans rows starts with that cell's text

### Requirement: A Japanese file that cannot be read whole is refused
Reading a Japanese act SHALL fail, naming the act and the place, when the file is no Word file, has no article, has a number that does not follow the one before it on its level, an item outside a paragraph, a sub-item outside an item, a caption without an article, or, after the first chapter begins, text whose style is not known.

#### Scenario: Level and number disagree
- **WHEN** a paragraph with the style of an item is numbered (2) instead of (ii)
- **THEN** reading fails and names the article

#### Scenario: Text would be lost
- **WHEN** a line between two articles has a style that is not known
- **THEN** reading fails and names the style and the place

### Requirement: Japan's Payment Services Act is held
The default corpus SHALL hold the Payment Services Act (Act No. 59 of 2009) with the key `psa`, as the unchanged English Word file of the Ministry of Justice's translation site, in the version of 1 June 2023. Its jurisdiction SHALL be Japan. Its notice SHALL say that it is a reference translation, that only the Japanese original has legal effect, and that supplementary provisions are not held. Its missing amendments SHALL be Acts No. 68 and No. 97 of 2022, No. 79 of 2023, No. 66 of 2025 and No. 64 of 2026. Its licence SHALL name the source, the Public Data License 1.0 and that the text was edited.

#### Scenario: Levels
- **WHEN** the act is read
- **THEN** it has 202 articles, 441 paragraphs, 444 items and 44 sub-items

#### Scenario: List of acts
- **WHEN** a caller lists the acts in the default folder
- **THEN** the Payment Services Act comes after the GENIUS Act, with its missing amendments, and the list's notice speaks of the texts of all three jurisdictions

#### Scenario: Search limited to Japan
- **WHEN** a caller searches for "Who may issue electronic payment instruments?" with the acts limited to `psa`
- **THEN** every result is a provision of Japan's act and names Japan as its jurisdiction

### Requirement: An act can be held on one machine only
The manifest SHALL say of every act whether it is local. The file of a local act SHALL be read from a folder of its own, set by `regulation.corpus.local-directory`. When the file is there and has the manifest's SHA-256, the act SHALL be held like any other. When it is missing, the agent SHALL start without the act. When it differs or cannot be read, the start SHALL fail with a message that names the file.

#### Scenario: File present
- **WHEN** the agent starts with the file of a local act in the local folder
- **THEN** questions and searches find its provisions

#### Scenario: File missing
- **WHEN** the file, or the whole local folder, is missing
- **THEN** the agent starts and holds the other acts

#### Scenario: File different
- **WHEN** the file does not have the SHA-256 of the manifest
- **THEN** the start fails and names the file

#### Scenario: File added or removed
- **WHEN** the agent starts again after a local file was added or removed
- **THEN** what is stored is replaced, and the act is held or no longer held

#### Scenario: Manifest does not say
- **WHEN** an entry of the manifest leaves out whether the act is local
- **THEN** the start fails and names the manifest

#### Scenario: File of a committed act missing
- **WHEN** the file of an act that is not local is missing
- **THEN** the start fails and names the file

### Requirement: A local act is never published
Git and the image build SHALL ignore the local folder. No file of a local act SHALL be committed. No committed report, eval file, recording or picture description SHALL name a provision of a local act, by address or by pinpoint. Reports, evals and recordings SHALL be made from committed acts only, and every check SHALL give the same result whether or not a local file is present.

#### Scenario: File in the local folder
- **WHEN** a file lies in the local folder
- **THEN** git and the image build leave it out

#### Scenario: Report names a local act
- **WHEN** a committed report holds the address or the pinpoint of a provision of a local act
- **THEN** a test fails and names the file and the words

#### Scenario: Committed files today
- **WHEN** the check runs on the repository
- **THEN** it finds nothing
