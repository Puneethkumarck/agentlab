## ADDED Requirements

### Requirement: The model is told to finish before a limit
The platform SHALL offer an advisor that adds one of the agent's two notices as a user message at the end of a request, when the run has taken a step, has not stopped, and at most three more steps fit into its limits. How many fit SHALL be the least of the steps left, the tokens left over twice the average tokens of a step, and the time left over the average time of a step. The first notice of a run SHALL be the one that allows a last round of look-ups. Every later one, and one when fewer than two steps fit, SHALL be the one that allows none. The notice SHALL name the step and the limit of steps, and say when the step is the last one that fits. The messages before it SHALL be unchanged, and later requests of the run SHALL repeat it at the same place, so that a request only ever adds to the one before. A request without a run context SHALL pass through unchanged.

#### Scenario: Last three steps
- **WHEN** a run of 16 steps has taken 13 and calls the model again
- **THEN** the request ends with the notice, which names step 14 of 16

#### Scenario: Last step
- **WHEN** one step is left
- **THEN** the notice says that it is the last one

#### Scenario: Tokens or time nearly used
- **WHEN** a run with many steps left has tokens or time for three more steps at most
- **THEN** the request ends with the notice

#### Scenario: A step is left for a repair
- **WHEN** a run has got a notice and calls the model again
- **THEN** the new notice allows no more look-ups

#### Scenario: The next request
- **WHEN** a run that got the notice calls the model again
- **THEN** the request starts with everything the last request held, that notice included, and ends with a new notice

#### Scenario: Enough left
- **WHEN** more than three more steps fit into the limits of a run, or has not taken a step
- **THEN** the request is unchanged
