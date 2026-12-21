## MODIFIED Requirements

### Requirement: Cut-off, empty and refused replies have a defined result
A reply cut off at the output token limit SHALL be treated as invalid without being parsed, and an empty reply as invalid; each gets the one repair, naming that cause. The repair of a cut-off reply SHALL have twice the output token limit, at most 20,000 tokens, and never less than the configured limit. A refusal of a call that is not a vote SHALL end the stage with `MODEL_REFUSED`, with no repair and no call to the fallback model.

#### Scenario: Cut off, even when the text parses
- **WHEN** the first reply stops at `max_tokens` with text that is valid for the schema
- **THEN** the repair says the reply was cut off, asks for a shorter one, and has a higher output token limit

#### Scenario: Empty reply
- **WHEN** the first reply has no text
- **THEN** the repair says the reply was empty, and the request holds no empty assistant message

#### Scenario: Refused
- **WHEN** the model refuses
- **THEN** the stage is stopped with `MODEL_REFUSED` after one request

## ADDED Requirements

### Requirement: A stage can ask for votes
`StageCaller` SHALL offer a vote: a stage call made several times with the same messages and input, each with its own number. A vote SHALL be checked and repaired like any stage call. A refused vote SHALL give an invalid result without a repair and without stopping the run. Any other stop SHALL end it with the run's outcome. Its requests SHALL carry the same stage and input headers as its siblings'.

#### Scenario: Refused
- **WHEN** the model refuses one of three votes
- **THEN** that vote is invalid after one request, and the other two get their results

#### Scenario: Guard trips on a vote
- **WHEN** a vote's reply carries personal data
- **THEN** the run stops with `GUARD_TRIPPED`
