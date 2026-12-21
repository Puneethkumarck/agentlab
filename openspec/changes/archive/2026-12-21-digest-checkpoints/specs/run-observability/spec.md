## ADDED Requirements

### Requirement: A resumed run is traced as its own
The run span and summary line of a resumed run SHALL name the earlier run, and their steps, tokens and cost SHALL count only what the resumed run did.

#### Scenario: Resumed after two stages
- **WHEN** a chain run resumes one that finished two stages and is answered
- **THEN** its span names the earlier run and counts one step and that call's tokens and cost
