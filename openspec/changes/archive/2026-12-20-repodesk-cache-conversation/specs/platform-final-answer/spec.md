## ADDED Requirements

### Requirement: The reminder stays in the conversation
When a run goes on after the reminder in the framework's tool loop, every later request SHALL hold the reply without an answer and the reminder at the place where they were sent, so that a request only ever adds to the one before.

#### Scenario: Look-up after the reminder
- **WHEN** the model answers the reminder with a tool call
- **THEN** the next request holds the reply, the reminder, the tool call and its result, in this order
