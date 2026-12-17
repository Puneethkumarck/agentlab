## ADDED Requirements

### Requirement: Loop selection
The property `research.loop` SHALL pick the active research engine: `framework` (the default, also when the property is absent) runs the framework loop, `hand-written` runs the hand-written loop. Any other value SHALL fail at startup.

#### Scenario: Default
- **WHEN** `research.loop` is not set
- **THEN** questions run on the framework loop

#### Scenario: Hand-written loop chosen
- **WHEN** `research.loop` is `hand-written`
- **THEN** questions run on the hand-written loop

### Requirement: Hand-written loop
The hand-written loop SHALL call `ChatClient` directly with tool-calling advisor auto-registration turned off, pass each `AssistantMessage` back unchanged and in order (AG-S5), run each reply's tool calls exactly once through the shared `ToolCallingManager`, end when the tool results return directly (the final answer) or when a reply has no tool calls, remind the model once when a reply ends without `final_answer`, and apply the run package's stop rules itself before each model call and after each reply.

#### Scenario: Assistant message passed back unchanged
- **WHEN** the model replies with a tool call whose message carries metadata
- **THEN** the next model request holds that same message, after the system and user messages, followed by the tool result

#### Scenario: Tools run once
- **WHEN** the model asks for `exchange_rate` and then `final_answer`
- **THEN** the exchange-rate tool runs exactly once and the run is answered after two model requests

#### Scenario: Stop rules applied by the loop
- **WHEN** the step cap is 1 and the first reply asks for a tool
- **THEN** the tool runs, no second model request is made, and the outcome is `STEP_LIMIT`

### Requirement: Same outcomes under both loops
Every business scenario of the research API SHALL pass under both loops, with the same outcome, error code, report and number of model and tool requests.

#### Scenario: Business suite under the hand-written loop
- **WHEN** the business tests run with `research.loop=hand-written`
- **THEN** every scenario passes as it does under the framework loop
