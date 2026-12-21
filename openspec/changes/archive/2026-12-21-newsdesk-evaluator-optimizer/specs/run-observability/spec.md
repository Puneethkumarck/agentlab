## ADDED Requirements

### Requirement: An agent can add to its run span
An agent SHALL be able to add attributes of its own to the span of a run that has not finished. They SHALL NOT become labels of a metric.

#### Scenario: Editor verdict
- **WHEN** the news desk adds the score of its editor to a run
- **THEN** the run span has the attribute and no meter has a tag for it
