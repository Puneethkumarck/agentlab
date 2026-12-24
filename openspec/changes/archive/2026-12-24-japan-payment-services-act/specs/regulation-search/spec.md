## MODIFIED Requirements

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
