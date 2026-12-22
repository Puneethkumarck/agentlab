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
