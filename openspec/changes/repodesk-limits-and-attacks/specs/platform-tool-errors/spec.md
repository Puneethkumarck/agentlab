## ADDED Requirements

### Requirement: The log of a tool error holds no message
A tool error SHALL be logged with the tool, the code and the exception's type, and without its message, which can repeat what a person asked or what a source says.

#### Scenario: Tool error logged
- **WHEN** a tool fails with a message that repeats its query
- **THEN** the log names the tool and the code and does not hold the query
