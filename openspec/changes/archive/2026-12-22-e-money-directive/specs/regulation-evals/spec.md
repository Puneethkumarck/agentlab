# Spec Delta

## ADDED Requirements

### Requirement: Questions about both acts
The dataset SHALL hold at least 4 questions whose answers need the e-money directive, at least two of which need provisions of both acts. They SHALL be written with their key and marks from the law's text, before any search or model has run on them. The questions about MiCA, their key and their marks SHALL stay as they are.

#### Scenario: Both acts needed
- **WHEN** a question needs both acts and the answer cites only MiCA
- **THEN** the question fails and the missing provision is named

### Requirement: Results name the acts they were measured with
The README SHALL say with which acts and how many questions each variant was measured, since a further act changes every search. Results measured with different acts SHALL NOT be compared as equals.

#### Scenario: Only the default variant ran again
- **WHEN** the default variant has a result with two acts and the others only with MiCA
- **THEN** the README says so beside the table
