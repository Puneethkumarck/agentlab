## ADDED Requirements

### Requirement: LangGraph4j changes only the engine
With the variant `langgraph`, a LangGraph4j graph SHALL run the loop: it asks the model, runs the lookups it asked for, and repeats until the run ends. For the same replies of the model it SHALL send the model the same requests as `graph`, with the model's reasoning and signatures unchanged.

#### Scenario: Same requests
- **WHEN** the model gives both variants the same replies, with reasoning, several lookups at once, an invalid answer or a reply without an answer
- **THEN** both send the same request bodies

#### Scenario: Second model
- **WHEN** the first model is down and the second one answers with reasoning
- **THEN** both variants send the second model the same request bodies

### Requirement: Limits, checks and telemetry stay the same
With the variant `langgraph`, limits, guards, the repair of an answer, citation checks, audit entries and metrics SHALL be those of `graph`. So SHALL the spans of model calls and lookups. The chat client's own span SHALL appear once per step instead of once per run.

#### Scenario: Same outcomes
- **WHEN** a run of `langgraph` reaches a limit, repeats a call, trips a guard, is refused by the model, or gives an invalid answer twice
- **THEN** it ends with the outcome and code that `graph` ends with

### Requirement: LangGraph4j stays invisible
The library's own limit to steps SHALL never end a run, its steps SHALL run on the thread of the request, and none of its exceptions SHALL reach a client.

#### Scenario: Many steps
- **WHEN** `regulation.run.max-steps` allows more steps than the library does by default, and the run needs them
- **THEN** the run answers

#### Scenario: Failure in a step
- **WHEN** both models are down
- **THEN** the reply is status 503 with `AGL-REG-0002` and the run ID, as with `graph`

#### Scenario: Trace
- **WHEN** a question is asked
- **THEN** the spans of model calls and lookups are under the span of the run, and the run counts once in the metrics

## MODIFIED Requirements

### Requirement: The variant is a setting
`regulation.variant` SHALL choose the tools and the system prompt together: `graph`, the default, has all four lookups, `search` has only `search_provisions` and `read_provision`, `one-search` has no tools, and `langgraph` has the lookups and the prompt of `graph`. A prompt SHALL name only tools its variant has. An unknown variant SHALL stop the start.

#### Scenario: Default
- **WHEN** a question is asked without the setting
- **THEN** the request offers all four lookups and `final_answer`

#### Scenario: Search only
- **WHEN** the agent runs with the variant `search`
- **THEN** the request offers neither `follow_references` nor `look_up_term`, and its prompt names neither

#### Scenario: No tools
- **WHEN** the agent runs with the variant `one-search`
- **THEN** the request offers no tools, and its prompt names none

#### Scenario: LangGraph4j
- **WHEN** the agent runs with the variant `langgraph`
- **THEN** the request offers the lookups of `graph`, and its prompt is that of `graph`, in the same version
