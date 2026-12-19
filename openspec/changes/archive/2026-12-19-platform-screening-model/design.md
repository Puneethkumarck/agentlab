## Context

`StageCaller` already gives typed, validated output with one repair, counts each call in the run, and names the stage on its chat span. What is missing is a second model with limits of its own, and a way to call it that does not go through `ModelFallbackAdvisor`.

## Decisions

**D1. The screening model has no fallback.** The spec of agent 3 (#131) says the agent stays silent when screening fails. `ModelFallbackAdvisor` has one breaker and one fallback: through it, an outage of the primary model would send every screening call to the fallback model, and an outage of the screening model would open the primary's breaker and move the whole run to the fallback. So `ScreeningModelAdvisor` retries transient errors as configured, sits behind the breaker `model-screening`, and then throws `ModelUnavailableException`. AG-M7 still holds: the agent's answers keep their fallback model.

**D2. One setting, `agentlab.model.screening`**, with `ids` by provider like `agentlab.model.ids`, `max-tokens` and `effort`. `max-tokens` is required: Claude Haiku 5.5 thinks by default and thinking counts towards it, so there is no safe default to guess. `effort` defaults to `low`, as AG-M6 advises for small steps. Retry and circuit breaker settings are shared with the primary model.

**D3. The agent builds the options and the `StageCaller`**, as agent 2 does for its stages (AG-M2: provider options stay in the agent's adapter). The platform gives it the settings (`screeningModel()`) and the advisor. `StageCaller` takes either advisor and nothing else, so a stage cannot be built without retries and cost.

**D4. The advisor records the call in the run**, as the fallback advisor does. A path that skipped this would be priced at 0.

## Risks

- `ModelPrice` is flat, but Claude Haiku 5.5 costs five times as much for a prompt above 100,000 tokens. Screening prompts stay far below that. #149 sets the lower price and says so.
