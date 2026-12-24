# regulation-references Specification

## Purpose
How the regulation assistant reads, from the text of an act, which provision refers to which and where each term is defined, and how it reports what it could not read.

## Requirements

### Requirement: References are read from the text
Reading an act SHALL find each place where a provision's text names an article, paragraph, point, title, chapter or annex by its number, or names one as "this", "that" or "those" followed by its kind. It SHALL read single ones, lists and ranges. A mention of a subparagraph SHALL count as one of the paragraph it is in.

#### Scenario: Single provision
- **WHEN** a text says "Article 3(1), point (a)"
- **THEN** it refers to the provision `3(1)(a)` of the same act

#### Scenario: List
- **WHEN** a text says "Articles 22, 23 and 24(3)"
- **THEN** it refers to those three provisions

#### Scenario: Range
- **WHEN** a text names a range of articles, paragraphs or points
- **THEN** it refers to each one the act has between the two ends, in the act's order, so a range over Article 110 includes Article 110a

### Requirement: A reference belongs to one provision
Each reference SHALL belong to the deepest provision whose own text holds it, and be kept once, with its wording. "This Article", "this paragraph", "this point" and "this Regulation" on their own SHALL not be references.

#### Scenario: Held once
- **WHEN** a point holds a reference
- **THEN** the reference belongs to the point, and not also to its paragraph and article

### Requirement: A reference is resolved from where it stands
A paragraph named without an article SHALL be one of the same article, and a point named without a paragraph one of the same paragraph, or of the same article when that has no numbered paragraphs. A title or chapter SHALL be resolved to that division of the act, not to each article in it.

#### Scenario: Paragraph of the same article
- **WHEN** Article 4(2) says "paragraph 1" or "paragraph 1 of this Article"
- **THEN** it refers to `4(1)`

#### Scenario: Title or chapter
- **WHEN** an article in Title III says "this Title", or another says "Title III, Chapter 6"
- **THEN** it refers to that title or chapter

### Requirement: "That" names the last one before it
"That Article", "that paragraph" and "that point" SHALL mean the last one of that kind named before it in the same numbered paragraph, its points included, or in the same article when that has no numbered paragraphs.

#### Scenario: That article
- **WHEN** a text says "Article 17 … paragraph 1 of that Article"
- **THEN** the second reference is to `17(1)`

### Requirement: Articles of other acts are never taken for the act's own
An act named after a list or range SHALL govern everything in it. "That Regulation" and "that Directive" SHALL mean the last act of that kind named before it in the same numbered paragraph. A reference to an act the corpus does not hold SHALL be kept with that act's number and the place in it. An act SHALL be recognised as held by its official identifier in the manifest. In text that an article adds to another law, a reference that names no act SHALL not be resolved to the act being read.

#### Scenario: Outside act
- **WHEN** a text says "Articles 10 to 14 of Regulation (EU) No 1093/2010"
- **THEN** the reference is kept as outside, with Regulation 1093/2010 and the articles, and none refers to Articles 10 to 14 of the act itself

#### Scenario: That regulation
- **WHEN** Article 35(2) of MiCA says "Article 46(4) and Article 48 of that Regulation"
- **THEN** both are outside, in Regulation 575/2013

#### Scenario: Law that is not known
- **WHEN** a text says "Article 3 of the Staff Regulations"
- **THEN** the reference is recorded as not understood, and not taken for Article 3 of the act itself

#### Scenario: Amendment split into points
- **WHEN** a paragraph says "Directive 2013/36/EU is amended as follows:" and its point says "in Article 4, paragraph 1 is replaced"
- **THEN** the point's reference is recorded as not understood, and not taken for Article 4 of the act itself

#### Scenario: Held act named by its number
- **WHEN** a text names MiCA as "Regulation (EU) 2023/1114"
- **THEN** the reference is resolved in MiCA

### Requirement: Nothing is dropped silently
A reference that cannot be read whole, or that names a provision the act does not have, SHALL be recorded as not understood with its text, and SHALL lead nowhere. A reference to an annex of the act itself SHALL be recorded as one to an annex, which the corpus does not hold.

#### Scenario: Provision that does not exist
- **WHEN** a text names an article the act does not have
- **THEN** the reference is recorded as not understood

#### Scenario: Form that is not known
- **WHEN** only a part of a reference's text can be read
- **THEN** all of it is recorded as not understood

#### Scenario: Annex
- **WHEN** a text says "Annex V or VI"
- **THEN** both are recorded as annexes of the act

### Requirement: Defined terms are read from the definitions
A provision that opens with a quoted term followed by "means" SHALL define that term. Every form the act gives SHALL lead to the same provision.

#### Scenario: Two forms
- **WHEN** MiCA is read
- **THEN** "distributed ledger technology" and "DLT" both lead to `mica:3(1)(1)`

#### Scenario: Whole list
- **WHEN** MiCA is read
- **THEN** each of the 51 definitions of Article 3(1) gives at least one term

### Requirement: A report shows what was read
`:agents:regulation:referenceReport` SHALL write `evals/reference-report.md` without a key, a model call or a database. For each act the report SHALL hold how many references are resolved, outside, to an annex and not understood, how many terms are defined, and the text and place of each reference not understood. A test SHALL fail when the committed report differs from a fresh one.

#### Scenario: Report written
- **WHEN** the task runs twice on the same corpus
- **THEN** both reports are the same

#### Scenario: Parser changed
- **WHEN** the parser reads a reference in another way and the report is not written again
- **THEN** a unit test fails

### Requirement: Forty references are checked by hand
The report SHALL hold a check by hand of 40 references of MiCA picked at random from the text, not from what the parser read. It SHALL show for each what it should be, what the parser made of it and whether that is right, and SHALL say how many were right and who checked them.

#### Scenario: Wrong reference
- **WHEN** one of the 40 was read wrongly
- **THEN** the report lists it, with whether it has been fixed since

### Requirement: References lead from one held act into another
A reference that names a held act by its number SHALL lead to the provision or title in that act. When that act has no such provision, as after a later version removed it, the reference SHALL be recorded as not understood, SHALL be listed in the report, and SHALL never lead to a provision of the act it stands in.

#### Scenario: From MiCA into the directive
- **WHEN** Article 50(1) of MiCA says "Article 12 of Directive 2009/110/EC"
- **THEN** the reference leads to `emd:12`, and following references into `emd:12` finds `mica:50(1)`

#### Scenario: Provision no longer held
- **WHEN** an act names Article 99 of another held act that has no Article 99
- **THEN** the reference is not understood, and the report lists its text and place

### Requirement: Points and subparagraphs written in short
"Paragraph 1(a)" SHALL name point (a) of paragraph 1. A subparagraph named before its article, as in "the sixth subparagraph of Article 3(3)", SHALL be read inside a list of articles too, and SHALL lead to the provision that holds the subparagraph.

#### Scenario: Point behind the paragraph's number
- **WHEN** Article 6(4) of the directive says "paragraph 1(a) of this Article"
- **THEN** the reference leads to `emd:6(1)(a)`

#### Scenario: Subparagraph in a list
- **WHEN** Article 16(1) of the directive names "Article 1(3), the sixth subparagraph of Article 3(3), Article 5(7)"
- **THEN** the references lead to `emd:1(3)`, `emd:3(3)` and `emd:5(7)`

### Requirement: "Thereof" names the act before it
Articles "thereof" SHALL belong to the last law named before them in the same sentence, when that is one act named by its number. When it is anything else, such as a treaty, "that Regulation", "this Directive" or several acts together, or when none is named, the reference SHALL be recorded as not understood.

#### Scenario: Article of the act just named
- **WHEN** a text says "Article 7 of Decision 1999/468/EC shall apply, having regard to the provisions of Article 8 thereof"
- **THEN** the second reference is to Article 8 of Decision 1999/468/EC, and not to Article 8 of the act itself

#### Scenario: Another law in between
- **WHEN** a sentence says "Directive 2014/65/EU and the Treaty apply, in particular Article 5 thereof"
- **THEN** the reference is not understood

#### Scenario: No act before it
- **WHEN** a sentence says "Article 44 thereof" and names no act before it
- **THEN** the reference is not understood

### Requirement: References of a US act climb by level
In a US public law, a section, subsection, paragraph, subparagraph, clause or subclause named by its label SHALL be resolved by the name of its level, starting from the provision it stands in. Lists and ranges SHALL lead to each provision named. "This section" and the like SHALL NOT be references. What names a level the act does not have there SHALL be recorded as not understood.

#### Scenario: Clause of the same subparagraph
- **WHEN** § 4(a)(7)(A)(v) says "clauses (i) through (iv)"
- **THEN** it refers to the four clauses of `genius:4(a)(7)(A)`

#### Scenario: Labels behind a name
- **WHEN** § 4(a)(2) says "paragraph (1)(A)"
- **THEN** it refers to `genius:4(a)(1)(A)`

#### Scenario: Smaller level first
- **WHEN** a text in § 4(a) says "clauses (iv) and (v) of paragraph (1)(A)"
- **THEN** it refers to `genius:4(a)(1)(A)(iv)` and `genius:4(a)(1)(A)(v)`

#### Scenario: Other section
- **WHEN** a text says "section 5" or "section 7(f) of this Act"
- **THEN** it refers to `genius:5` or `genius:7(f)`

### Requirement: Other US laws are outside acts
A provision "of" another law, or one the file links, SHALL be kept as outside with that law's name and the place in it, and SHALL never be taken for one of the act itself. Words and the link behind them SHALL be one reference. In a provision that amends another law, a reference that names no law SHALL be recorded as not understood, and one that names the GENIUS Act SHALL lead into it.

#### Scenario: Section of another act
- **WHEN** § 2(1) says "section 3 of the Federal Deposit Insurance Act (12 U.S.C. 1813)"
- **THEN** there is one reference, outside, to the Federal Deposit Insurance Act, and none to `genius:3`

#### Scenario: The act named in an amendment
- **WHEN** § 17(a) quotes "as such terms are defined in section 2 of the GENIUS Act"
- **THEN** that reference leads to `genius:2`

#### Scenario: Unnamed law in an amendment
- **WHEN** § 11(d)(1) says "in subsection (a)" of the law it amends
- **THEN** the reference is not understood, and not taken for a subsection of § 11

### Requirement: Defined terms of a US act come from its marks
Each term the file marks inside a definition SHALL be a defined term of the act that leads to the provision defining it. A term marked in text quoted for another law SHALL NOT be one.

#### Scenario: Definition
- **WHEN** the GENIUS Act is read
- **THEN** "payment stablecoin" leads to `genius:2(22)`, and each of the 33 definitions of § 2 gives a term

#### Scenario: Term of another law
- **WHEN** the GENIUS Act is read
- **THEN** "security", which § 17 adds to other laws, is no defined term

#### Scenario: Mark without a definition
- **WHEN** a marked provision only mentions the term, as in "the scope of the term"
- **THEN** it does not become a definition of the term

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
