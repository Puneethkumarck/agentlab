# Spec Delta

## ADDED Requirements

### Requirement: Questions about US law and comparisons
The dataset SHALL hold at least 6 questions whose answers need the GENIUS Act, at least 3 of which compare EU and US law and must cite both. They SHALL be written with their key and marks from the law's text, before any search or model has run on them. The earlier questions, their key and their marks SHALL stay as they are.

#### Scenario: Only one side cited
- **WHEN** a question compares EU and US law and the answer cites only MiCA
- **THEN** the question fails and the missing provision is named

#### Scenario: Default variant with three acts
- **WHEN** the default variant has run with three acts
- **THEN** the README gives its result with the acts held, and at least 80% of the questions passed
