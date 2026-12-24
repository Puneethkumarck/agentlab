## MODIFIED Requirements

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
