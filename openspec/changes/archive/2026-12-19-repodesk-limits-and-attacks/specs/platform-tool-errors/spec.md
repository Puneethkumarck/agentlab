## ADDED Requirements

### Requirement: The log of a tool error holds no message
A tool error SHALL be logged with the tool, the code and the exception's type, and without its message, which can repeat what a person asked or what a source says. The name of a tool that does not exist SHALL NOT be logged either, since the model made it up.

#### Scenario: Tool error logged
- **WHEN** a tool fails with a message that repeats its query
- **THEN** the log names the tool and the code and does not hold the query

#### Scenario: Unknown tool logged
- **WHEN** the model calls a tool that does not exist
- **THEN** the log holds code 106 and not the name

### Requirement: The log of a repair holds no text of the answer
When a final answer is sent back for repair, the log SHALL hold the run's ID and the number of problems, and not the problems, which can quote the answer.

#### Scenario: Answer with a foreign link
- **WHEN** an answer is sent back because of a link
- **THEN** the log does not hold the link
