## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: A caller sees which acts are held
Once the laws are stored, `GET /v1/acts` SHALL list each act held, in the manifest's order, with its key, short name, title, identifier, version date, origin, licence, number of provisions, jurisdiction, notice and missing amendments. The list's own notice SHALL hold the notice of every act held, each once. A failure SHALL be an API error with an `AGL-REG` code.

#### Scenario: Acts listed
- **WHEN** a caller asks for the acts
- **THEN** the reply lists them with version date, number of provisions, jurisdiction, notice and missing amendments, and carries the notices of all of them, a repeated one once

#### Scenario: Database down
- **WHEN** Postgres cannot be reached
- **THEN** the reply is status 500 with `AGL-REG-0004` and no internal detail

### Requirement: The GENIUS Act is held
The default corpus SHALL hold Public Law 119-27 of 2025-07-18 with the key `genius`, as the unchanged official XML from govinfo. Its jurisdiction SHALL be the United States, and its notice SHALL say that a US public law is held as enacted, without later amendments.

#### Scenario: Three acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** MiCA, the E-Money Directive and the GENIUS Act are there in this order, the first two of the European Union and the third of the United States, and the list's notice speaks of both EU and US texts

#### Scenario: Search limited to US law
- **WHEN** a caller searches with the acts limited to `genius`
- **THEN** every result is a provision of the GENIUS Act
