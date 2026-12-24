# regulation-search Specification

## Purpose

Which provisions are searched, how they are ranked by meaning and by words, and how a caller searches without a model call.

## Requirements

### Requirement: What is searched
Each paragraph, and each article without paragraphs, SHALL be searched by the title of its article and its text. One that is longer than the embedding model reads (512 tokens) SHALL be searched by its points, and by its own words outside them. Own words that are still too long SHALL be compared by meaning in pieces that fit, each with the article's title in front, and the closest piece SHALL count; by words they SHALL be searched whole. What an article says before its first paragraph SHALL be searched under the article. No text SHALL be cut or averaged. A text that cannot be split to fit SHALL stop the start, naming the provision.

#### Scenario: Ordinary paragraph
- **WHEN** a paragraph with points fits the model
- **THEN** it is searched as one text, and its points are not searched on their own

#### Scenario: Long paragraph
- **WHEN** a paragraph is too long
- **THEN** each of its points is searched with the article's title in front, and so are the sentences outside its points, under the paragraph's address

#### Scenario: Paragraph with a long table
- **WHEN** a paragraph without points holds a table that is too long, and a search is about its last row
- **THEN** the paragraph is found once, under its own address and with its whole text

### Requirement: Results are ranked by meaning and by words
A search SHALL rank 20 provisions by the distance between vectors and 20 by the searched words, in one SQL statement, and SHALL merge them by reciprocal rank with k = 60, ties by address. The embedding model SHALL run inside the agent, without a key. The searched words SHALL be embedded with the model's query prefix, and provisions without it.

#### Scenario: Found both ways
- **WHEN** one provision is first by meaning and by words, and others are found one way only
- **THEN** it comes first, and each result carries the ranks it has

#### Scenario: Same score
- **WHEN** two provisions have the same score
- **THEN** they are ordered by address

#### Scenario: Plain question
- **WHEN** a caller searches MiCA for "Can e-money token holders earn interest?"
- **THEN** a paragraph of Article 50 is among the first five results

### Requirement: Words are weighed
The ranking by words SHALL be BM25 with k1 = 1.2 and b = 0.75: a word SHALL count less with each repetition, more the fewer searched provisions hold it, and less in a provision longer than the average. Any of the searched words SHALL be enough to be ranked. The counts SHALL be taken from the acts that are searched.

#### Scenario: Long provision that repeats a common word
- **WHEN** a caller searches for "interest on tokens", and a long provision says "tokens" many times while a short one says "interest on tokens" once
- **THEN** the short one is first by words

#### Scenario: Same word, different length
- **WHEN** a long and a short provision each hold the searched word once
- **THEN** the short one comes first by words

#### Scenario: Rare word
- **WHEN** two provisions of the same length each hold one searched word, and more provisions hold the first word than the second
- **THEN** the one with the rarer word comes first by words

#### Scenario: One word often, or two words once
- **WHEN** one provision repeats a searched word five times, and another of the same length holds two equally rare searched words once each
- **THEN** the one with both words comes first by words

#### Scenario: Rare in the acts that are searched
- **WHEN** a word is rare in the searched act and common in another
- **THEN** it counts as rare

### Requirement: Search within named acts
A search SHALL take an optional list of act keys and SHALL then rank only provisions of those acts. Once the laws are stored, an act that is not held SHALL be refused with status 400 and `AGL-REG-0200`, naming the acts that are held.

#### Scenario: Unknown act
- **WHEN** a caller searches in `psd2`
- **THEN** the reply is status 400 with `AGL-REG-0200` and lists the acts held

### Requirement: A caller searches without a model call
Once the laws are stored, `POST /v1/searches` SHALL return at most 20 results, each with address, pinpoint, jurisdiction, article title, text and its rank by meaning and by words. Words that are blank, longer than 400 characters, longer than the embedding model reads or hold a NUL character, and more than 20 acts, SHALL be refused with status 400 and `AGL-REG-0003`.

#### Scenario: Pinpoint
- **WHEN** `lantern:4(1)` is found
- **THEN** its pinpoint is "Lantern Regulation Art. 4(1)"

#### Scenario: Blank search
- **WHEN** the words are blank
- **THEN** the reply is status 400 with `AGL-REG-0003` and names the field

#### Scenario: Jurisdiction
- **WHEN** provisions of acts of two jurisdictions are found
- **THEN** each result names the jurisdiction of its own act
