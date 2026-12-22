# Spec Delta

## ADDED Requirements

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
