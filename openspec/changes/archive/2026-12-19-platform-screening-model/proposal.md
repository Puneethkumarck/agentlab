## Why

An agent has one model for everything, and a fallback for it. The team Slack agent has to decide for every channel message whether it is a question for it (#149). That needs a small, cheap model beside the one that answers (#148).

## What Changes

- An agent can name a screening model, with its own output limit and effort.
- A stage can be called on it. The call has a price, counts towards its run, and shows in the trace under its stage's name.
- When the screening model is down, the call fails. It never goes to the fallback model and does not touch the primary model's circuit breaker.
- An agent that names no screening model is unchanged.

## Capabilities

### New Capabilities

- `platform-screening-model`: the setting, the call, and what happens in an outage.

### Modified Capabilities

- `platform-model-access`: startup fails when the screening model has no ID or price.
- `platform-stage-output`: a stage on the screening model does not fall back.
- `model-resilience`: the fallback is for the primary model's calls.
- `run-cost`: the screening model needs a price too.

## Impact

`platform-core` only. `AgentModelProperties` gets one more component, so tests that build it by hand pass `null`. No agent sets it yet: #149 does.
