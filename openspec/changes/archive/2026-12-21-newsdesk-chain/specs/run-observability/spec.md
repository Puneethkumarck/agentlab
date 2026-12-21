## MODIFIED Requirements

### Requirement: Variant and stage in the trace
A run started with a variant SHALL carry it on its run span (`agentlab.run.variant`) and in its summary line (`variant`). A model call made by a stage SHALL carry the stage's name on its chat span (`agentlab.stage`) and, when the model that answered has a price, the call's cost in USD (`agentlab.call.cost_usd`). A run without a variant and a call outside a stage SHALL carry none of these.

#### Scenario: Stage call of a variant
- **WHEN** a run of the variant `baseline` calls the stage `digest`
- **THEN** the run span and the summary name `baseline`, and the chat span names `digest` and the call's cost

#### Scenario: Agent 1
- **WHEN** the research assistant answers a question
- **THEN** its run span, chat spans and summary line are as before

#### Scenario: Model without a price
- **WHEN** a stage is answered by a model that has no price
- **THEN** its chat span names the stage and no cost
