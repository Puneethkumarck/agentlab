## ADDED Requirements

### Requirement: References of a Japanese act by number
In a Japanese act in English, the reader SHALL read a place from the article down to the sub-item, lists and ranges of them, and chapters and sections. A bare paragraph or item SHALL be one of the provision it stands in. "The items of", "the proviso to", "the main clause of" and "the first sentence of" a place SHALL lead to that place. "The following items" and "this Article", "this paragraph" and "this item" on their own SHALL not be references.

#### Scenario: From the article down
- **WHEN** a text says "Article 40, paragraph (1), items (vii) and (viii)"
- **THEN** it refers to `40(1)(vii)` and `40(1)(viii)`

#### Scenario: Article with one unnumbered paragraph
- **WHEN** a text says "Article 87, item (ii)" and Article 87 has one paragraph
- **THEN** it refers to `87(1)(ii)`

#### Scenario: Range that ends in a paragraph
- **WHEN** a text says "Article 62-24 through Article 62-26, paragraph (1)"
- **THEN** it refers to each article from 62-24 up to 62-25, and to `62-26(1)`

#### Scenario: Excluded items
- **WHEN** a text says "Article 41 (excluding paragraphs (1) and (2))"
- **THEN** it refers to Article 41 and to `41(1)` and `41(2)`, not to paragraphs of its own article

### Requirement: References of a Japanese act by position
The reader SHALL resolve "the preceding" and "the following" article, paragraph and item, with a number of them where one is given, in the order of the act and from the article, paragraph or item the words stand in. "Of the preceding Article", "of the following Article", "of that Article" and "of that paragraph" SHALL own the places in front of them. "That" SHALL name the last one of its kind named before it in the same provision, together with its law. "The preceding" and "the following" chapter and section SHALL be read the same way. Of a place named behind "as applied mutatis mutandis pursuant to", and of one named only in a bracket that belongs to another place and has ended, "that" SHALL not take its place. When the last one named could not be read, "that" SHALL be not understood as well.

#### Scenario: Preceding paragraph from an item
- **WHEN** an item of `3(2)` says "the preceding paragraph"
- **THEN** it refers to `3(1)`

#### Scenario: Neighbour of an inserted article
- **WHEN** `63-24(2)(i)` says "paragraph (2) of the following Article"
- **THEN** it refers to `63-25(2)`, and "the following Article" said in Article 62-2 would be 62-3

#### Scenario: Several at once
- **WHEN** item (iv) says "the preceding three items"
- **THEN** it refers to items (i), (ii) and (iii) of the same paragraph

#### Scenario: That paragraph after a place it is applied through
- **WHEN** a text says "Article 955, paragraph (1) of the Companies Act as applied mutatis mutandis pursuant to Article 20, paragraph (4), … in that paragraph"
- **THEN** the last one is Article 955, paragraph (1) of the Companies Act

#### Scenario: First and last place
- **WHEN** the first paragraph of an article says "the preceding paragraph", or the last article says "the following Article"
- **THEN** the reference is reported as not understood

### Requirement: Other laws and orders in a Japanese act
A law named behind a place or a list of places SHALL own all of them, also where brackets stand between them. "That Act" SHALL be the last law, not an order, named before it in the same provision. A place of a law whose name the reader cannot read SHALL be not understood, and so SHALL a law's name that a full stop cuts in two. A law named without a place, and an order such as a Cabinet Office Order, SHALL be a reference to an outside act with its name.

#### Scenario: List of another law
- **WHEN** Article 101 says "Article 2, paragraph (28) through Article 2, paragraph (32) and Article 52-63 through Article 52-83 of the Banking Act"
- **THEN** every one of them is outside the corpus in the Banking Act, and none leads to an article of the act itself

#### Scenario: Paragraph of that Article
- **WHEN** a text says "Article 2, paragraph (2) of the Trust Business Act (Act No. 154 of 2004) or … paragraph (6) of that Article"
- **THEN** the second is Article 2, paragraph (6) of the Trust Business Act

#### Scenario: Order
- **WHEN** a text says "pursuant to the provisions of Cabinet Office Order"
- **THEN** it refers to the outside act "Cabinet Office Order"

### Requirement: Replacement wording is not read from where it is quoted
A place named inside quotation marks, or in any but the first column of a table, SHALL be reported as not understood. A law or an order named there without a place SHALL be a reference to an outside act. The first column SHALL name provisions of the law whose provisions the table is about.

#### Scenario: Quoted phrase
- **WHEN** Article 41(2) says that a phrase is replaced with "any of the items of Article 40, paragraph (1)"
- **THEN** the quoted place is reported as not understood

#### Scenario: Table about another law
- **WHEN** a row under Article 101(2) starts with "Article 52-63, paragraph (1)"
- **THEN** it names the Banking Act's article

### Requirement: Nothing named in a Japanese act is dropped
Each place that a Japanese act's text names SHALL be in a reference: to a provision, a division or an outside act, or as not understood. A place the act does not have SHALL be not understood. Where only the word "paragraph" or a comma is missing, as in "Article 940, (1)", the place SHALL be read.

#### Scenario: Slip in the translation
- **WHEN** Article 63-23(1) names "Article 2, paragraph (xviii)", which does not exist
- **THEN** the report lists it as not understood

### Requirement: Defined terms of a Japanese act
A term SHALL be defined where the text says "The term "X" as used in this Act means", also for a chapter, a paragraph or an item, and also for a second or third term in the same sentence. A term defined in several places SHALL lead to each. Words coined in passing with "hereinafter referred to as" SHALL not count.

#### Scenario: Plural form
- **WHEN** the model looks up "electronic payment instruments"
- **THEN** it gets Article 2(5) of the Payment Services Act, which defines the singular

#### Scenario: Three terms in one paragraph
- **WHEN** `2(10)` defines three terms
- **THEN** each of them leads to `2(10)`

### Requirement: Forty references of the Payment Services Act are checked
The report SHALL hold a check of 40 mentions of the act, drawn by a fixed rule for its wording, labelled from the text alone by a reader that did not see what the code made of them. It SHALL say who checked them and how many were right at first.

#### Scenario: The same forty
- **WHEN** the draw is repeated with its seed
- **THEN** it gives the mentions in the committed check
