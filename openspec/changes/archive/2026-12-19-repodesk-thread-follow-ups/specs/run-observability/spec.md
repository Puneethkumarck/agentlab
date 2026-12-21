## ADDED Requirements

### Requirement: An agent can keep text out of the recorded history
An agent SHALL be able to mark a part of a message it sends to the model as withheld. The payload record SHALL then hold a note in place of that part, and the rest of the message as before. An agent that marks nothing SHALL be recorded as before.

#### Scenario: Withheld part
- **WHEN** a model call's message has a part marked as withheld
- **THEN** the call's log record holds the message with a note in place of that part
