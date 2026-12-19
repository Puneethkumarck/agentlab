## ADDED Requirements

### Requirement: Full gate covers the root checks
`make check` SHALL run everything `make fast` runs, the hardcoded-key check of the workflows and the tests of the workflows' scripts included.

#### Scenario: Broken workflow script
- **WHEN** a test of a script in `.github/scripts` fails
- **THEN** `make fast` and `make check` both fail
