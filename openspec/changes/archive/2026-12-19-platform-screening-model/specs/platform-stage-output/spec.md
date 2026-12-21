## MODIFIED Requirements

### Requirement: A stage call is an ordinary model call of its run
Each model call of a stage, the repair included, SHALL count as a step of the run, and pass the run budget and the output guard. A stage on the primary model SHALL fall back to the fallback model like any other call; a stage on the screening model SHALL NOT. When the run stops, the stage SHALL end with the run's outcome, not as invalid. A model outage SHALL be thrown as `ModelUnavailableException`. Stages of one run are separate conversations: the payload record SHALL hold each stage's own messages, and a later stage's repair SHALL keep the fallback model's thinking.

#### Scenario: Repair is a step
- **WHEN** a stage needs its repair
- **THEN** the run counts two steps and the tokens of both calls

#### Scenario: Step limit before the repair
- **WHEN** the first reply is invalid and the run has no steps left
- **THEN** the stage is stopped with `STEP_LIMIT` after one request

#### Scenario: Guard trips on a reply
- **WHEN** a valid reply carries personal data in an escaped JSON string
- **THEN** the stage is stopped with `GUARD_TRIPPED`

#### Scenario: Fallback model
- **WHEN** the default model stays unavailable after its retries
- **THEN** the fallback model gets the same schema and effort, its valid reply gives the record, and a repair goes to the fallback model too

#### Scenario: Second stage in the payload record
- **WHEN** a run makes two stage calls with prompts of the same length
- **THEN** the second call's payload record holds its system and user messages

#### Scenario: Later stage after a switch
- **WHEN** an earlier stage switched the run to the fallback model and a later stage's reply from that model needs its repair
- **THEN** the repair carries the reply with its thinking

#### Scenario: Both models down
- **WHEN** both models stay unavailable
- **THEN** the call throws `ModelUnavailableException`
