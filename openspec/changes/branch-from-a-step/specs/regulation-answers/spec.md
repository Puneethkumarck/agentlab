## ADDED Requirements

### Requirement: The ID of a branch is refused
A question sent with the ID of a branch SHALL be refused as an ID that is taken, whatever the question, because a branch may rest on a changed lookup result.

#### Scenario: Same question
- **WHEN** a client sends the ID of a branch with the question of its original
- **THEN** it gets the error for a taken ID, and no model is asked
