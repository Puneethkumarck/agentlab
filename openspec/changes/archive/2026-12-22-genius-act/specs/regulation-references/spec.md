# Spec Delta

## ADDED Requirements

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
