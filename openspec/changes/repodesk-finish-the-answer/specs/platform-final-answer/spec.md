## ADDED Requirements

### Requirement: The model is told to finish before a limit
The platform SHALL offer an advisor that adds the agent's notice as a user message at the end of a request, when the run has taken a step, has not stopped, and has at most three steps left or has used three quarters of its tokens or its time. The notice SHALL name the step and the limit of steps, and say when the step is the last one. The messages before it SHALL be unchanged, and it SHALL NOT be kept for later requests. A request without a run context SHALL pass through unchanged.

#### Scenario: Last three steps
- **WHEN** a run of 16 steps has taken 13 and calls the model again
- **THEN** the request ends with the notice, which names step 14 of 16

#### Scenario: Last step
- **WHEN** one step is left
- **THEN** the notice says that it is the last one

#### Scenario: Tokens or time nearly used
- **WHEN** a run with many steps left has used three quarters of its tokens or of its time
- **THEN** the request ends with the notice

#### Scenario: Enough left
- **WHEN** a run has more than three steps and more than a quarter of its tokens and time left, or has not taken a step
- **THEN** the request is unchanged
