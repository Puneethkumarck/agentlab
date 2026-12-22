# Spec Delta

## ADDED Requirements

### Requirement: The manifest names each act's format
The manifest SHALL give each act a format, either a consolidated EU act or a US public law. The format SHALL decide which parser and which reference reader read the act. The start SHALL fail when the format is missing or unknown. The version of each parser SHALL be part of what decides whether the stored corpus is current.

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
The default corpus SHALL hold Public Law 119-27 of 2025-07-18 with the key `genius`, as the unchanged official XML from govinfo. The list of acts SHALL carry a notice that a US public law is held as enacted, without later amendments.

#### Scenario: Three acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** MiCA, the E-Money Directive and the GENIUS Act are there in this order, and the notice speaks of both EU and US texts

#### Scenario: Search limited to US law
- **WHEN** a caller searches with the acts limited to `genius`
- **THEN** every result is a provision of the GENIUS Act
