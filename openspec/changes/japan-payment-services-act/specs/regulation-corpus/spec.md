## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: The manifest names each act's format
The manifest SHALL give each act a format, one of a consolidated EU act, a US public law or a Japanese act in English. The format SHALL decide which parser and which reference reader read the act. The start SHALL fail when the format is missing or unknown. The version of each parser SHALL be part of what decides whether the stored corpus is current.

#### Scenario: Format missing
- **WHEN** an act in the manifest has no format
- **THEN** reading the corpus fails and names the manifest

#### Scenario: One parser changed
- **WHEN** the version of the parser for US public laws rises
- **THEN** a corpus stored before is stored again

### Requirement: The GENIUS Act is held
The default corpus SHALL hold Public Law 119-27 of 2025-07-18 with the key `genius`, as the unchanged official XML from govinfo. Its jurisdiction SHALL be the United States, and its notice SHALL say that a US public law is held as enacted, without later amendments.

#### Scenario: Three acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** the first three are MiCA, the E-Money Directive and the GENIUS Act in this order, the first two of the European Union and the third of the United States, and the list's notice speaks of both EU and US texts

#### Scenario: Search limited to US law
- **WHEN** a caller searches with the acts limited to `genius`
- **THEN** every result is a provision of the GENIUS Act
