## MODIFIED Requirements

### Requirement: The model is told to finish before a limit
The platform SHALL offer an advisor that adds one of the agent's two notices as a user message at the end of a request, when the run has taken a step, has not stopped, and fewer than four more steps fit into its limits. How many fit SHALL be the least of the steps left, the tokens left over twice the average tokens of a step, and the time left over the average time of a step. The first notice of a run SHALL be the one that allows a last round of look-ups, when at least three steps fit: the look-ups, the answer and one correction. Every later one, and a first one when fewer fit, SHALL be the one that allows none. The notice SHALL name the step and the limit of steps, and say when the step is the last one that fits. The messages before it SHALL be unchanged, and later requests of the run SHALL repeat it at the same place, so that a request only ever adds to the one before. A request without a run context SHALL pass through unchanged.

#### Scenario: Last three steps
- **WHEN** a run of 16 steps has taken 13 and calls the model again
- **THEN** the request ends with the notice, which names step 14 of 16

#### Scenario: Last step
- **WHEN** one step is left
- **THEN** the notice says that it is the last one

#### Scenario: Tokens or time nearly used
- **WHEN** a run with many steps left has tokens or time for fewer than four more steps
- **THEN** the request ends with the notice

#### Scenario: A step is left for a repair
- **WHEN** a run has got a notice and calls the model again
- **THEN** the new notice allows no more look-ups

#### Scenario: The next request
- **WHEN** a run that got the notice calls the model again
- **THEN** the request starts with everything the last request held, that notice included, and ends with a new notice

#### Scenario: Enough left
- **WHEN** four or more steps fit into the limits of a run, or has not taken a step
- **THEN** the request is unchanged

#### Scenario: Room for a correction
- **WHEN** a run has used 251,148 of 400,000 tokens in 11 steps
- **THEN** the notice allows one round of look-ups, and the answer and one correction still fit

#### Scenario: Too little left for look-ups
- **WHEN** a run gets its first notice with fewer than three steps left
- **THEN** that notice allows no look-ups
