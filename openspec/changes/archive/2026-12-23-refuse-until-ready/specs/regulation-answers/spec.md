## ADDED Requirements

### Requirement: A question waits until the laws are stored
Until the agent reports ready, `POST /v1/questions` SHALL refuse a valid question with 503 `AGL-REG-0203`, the header `Retry-After: 5` and a message that says the laws are still being loaded and to try again shortly. This SHALL hold for every variant, and also while a stored corpus is being replaced. No model call SHALL be made and no run saved. The refusal SHALL be logged as information, not as an error. A corpus that is missing once the agent is ready SHALL stay an internal error.

#### Scenario: First start
- **WHEN** a question is sent to any variant while the database holds no laws yet
- **THEN** the reply is 503 `AGL-REG-0203` with `Retry-After: 5`, no model was called and no run was saved

#### Scenario: Laws stored
- **WHEN** the same question is sent once the agent reports ready
- **THEN** it is answered

#### Scenario: Corpus being replaced
- **WHEN** the agent starts with other acts than the stored ones, and a question is sent before they are stored
- **THEN** the reply is 503 `AGL-REG-0203`, and nothing is answered from the earlier acts

#### Scenario: Corpus missing later
- **WHEN** the stored corpus is gone although the agent is ready, and a question is sent to the variant `langgraph`
- **THEN** the reply is 500 `AGL-REG-0004`
