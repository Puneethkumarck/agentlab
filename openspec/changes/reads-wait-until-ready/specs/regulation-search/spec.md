## MODIFIED Requirements

### Requirement: Search within named acts
A search SHALL take an optional list of act keys and SHALL then rank only provisions of those acts. Once the laws are stored, an act that is not held SHALL be refused with status 400 and `AGL-REG-0200`, naming the acts that are held.

#### Scenario: Unknown act
- **WHEN** a caller searches in `psd2`
- **THEN** the reply is status 400 with `AGL-REG-0200` and lists the acts held

### Requirement: A caller searches without a model call
Once the laws are stored, `POST /v1/searches` SHALL return at most 20 results, each with address, pinpoint, article title, text and its rank by meaning and by words. Words that are blank, longer than 400 characters, longer than the embedding model reads or hold a NUL character, and more than 20 acts, SHALL be refused with status 400 and `AGL-REG-0003`.

#### Scenario: Pinpoint
- **WHEN** `lantern:4(1)` is found
- **THEN** its pinpoint is "Lantern Regulation Art. 4(1)"

#### Scenario: Blank search
- **WHEN** the words are blank
- **THEN** the reply is status 400 with `AGL-REG-0003` and names the field
