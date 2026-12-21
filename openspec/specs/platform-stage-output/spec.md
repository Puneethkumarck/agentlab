# platform-stage-output Specification

## Purpose

How a workflow stage, which offers the model no tools, gets typed output that code has validated, with one repair. Every later stage follows this way. The news desk baseline's recordings (#93, 2026-12-19, `claude-opus-5-5`) show it on the real model: the schema was accepted and all five replies were valid without a repair, with every enum value in the schema's letter case.

## Requirements

### Requirement: A stage asks for native structured output
A stage SHALL get its typed output through `StageCaller`, which asks the provider for native structured output with a schema generated from the stage's Java record. The request SHALL offer no tools, set no tool choice and set no sampling parameter. `StageCaller` SHALL refuse at construction options that cannot carry an output schema, or that name tools, a tool choice, a web search tool, a skill or a sampling parameter.

#### Scenario: Request on the wire
- **WHEN** a stage calls the default Anthropic model
- **THEN** the request carries the record's schema in `output_config.format` beside the configured effort, with no `tools`, `tool_choice`, `temperature`, `top_p` or `top_k`

#### Scenario: Valid reply
- **WHEN** the model's reply matches the schema and the stage's rules
- **THEN** the stage gets the record after one model call

#### Scenario: Options without structured output
- **WHEN** a `StageCaller` is built with options that cannot carry an output schema, or that name a tool, a tool choice or a sampling parameter
- **THEN** it fails with a message naming the reason

### Requirement: Rejected ways to typed stage output
A stage SHALL NOT get its output through a final-answer tool (no stage calls tools, ADR-0003), a forced tool choice (a 400, AG-S2), `.entity(...)` (a refusal, a cut-off and a stopped run all look like a parse error), Spring AI's `StructuredOutputValidationAdvisor` (schema only; by default its repeats run inside the budget and guard), a direct `ChatModel` call (skips budget, guard and fallback), or format instructions in the prompt alone.

#### Scenario: A later stage needs typed output
- **WHEN** a later ticket adds a stage or a vote
- **THEN** it calls `StageCaller` with its own record, rules and messages

### Requirement: One repair that says what was wrong
Code SHALL validate every reply against the schema and then against the stage's own rules. On a miss the stage SHALL call the model once more with its earlier messages, the model's reply unchanged, and the versioned repair prompt naming the problems. A reply still invalid after that SHALL give an invalid result holding the problems, with no further call. A reply with no text SHALL NOT be sent back as an assistant message. An enum value that differs from an allowed one only in letter case SHALL be read as that value, and problems SHALL be named in English whatever the host's language.

#### Scenario: Schema broken, then repaired
- **WHEN** the first reply leaves out a required field and the second is valid
- **THEN** the second request carries the first reply and a message naming the missing field, and the stage gets the second reply's record

#### Scenario: Stage rule broken
- **WHEN** a reply matches the schema but breaks one of the stage's rules
- **THEN** the repair names that rule's problem

#### Scenario: Enum value in another letter case
- **WHEN** a reply is valid but for an enum value written `Grain` where the schema allows `GRAIN`
- **THEN** the stage gets the record with `GRAIN` after one model call

#### Scenario: Not JSON
- **WHEN** the first reply is not JSON
- **THEN** the repair says the reply could not be read as JSON

#### Scenario: Invalid twice
- **WHEN** both replies are invalid
- **THEN** the result is invalid with the second reply's problems, after exactly two model calls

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

### Requirement: A stage call names its stage and input
Every stage call SHALL name its stage and the input it was given (item or story numbers), so a recording can be matched to it whatever the prompt's wording. On Anthropic options the request SHALL carry them in the `X-Stage` and `X-Stage-Input` headers, the repair and a call to the fallback model included. They SHALL NOT appear in the request's body, and the header names SHALL NOT name the project.

#### Scenario: First call and repair
- **WHEN** the stage `berths` is called with items 1 and 2 and needs its repair
- **THEN** both requests carry `X-Stage: berths` and `X-Stage-Input: items=1,2`, and the body is the same as without them

#### Scenario: Fallback model
- **WHEN** the call goes to the fallback model
- **THEN** that request carries the same two headers

#### Scenario: Options of another provider
- **WHEN** the stage's options are not Anthropic's
- **THEN** the call is made without the headers

### Requirement: A stage can ask for votes
`StageCaller` SHALL offer a vote: a stage call made several times with the same messages and input, each with its own number. A vote SHALL be checked and repaired like any stage call. A refused vote SHALL give an invalid result without a repair and without stopping the run. Any other stop SHALL end it with the run's outcome. Its requests SHALL carry the same stage and input headers as its siblings'.

#### Scenario: Refused
- **WHEN** the model refuses one of three votes
- **THEN** that vote is invalid after one request, and the other two get their results

#### Scenario: Guard trips on a vote
- **WHEN** a vote's reply carries personal data
- **THEN** the run stops with `GUARD_TRIPPED`
