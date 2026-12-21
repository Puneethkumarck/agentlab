## Why

A run that moves to the fallback model must drop the primary model's thinking (AG-M7). The run decided what was old by comparing a request with the history of the call that switched it. Votes of the news desk's parallel variant run side by side in one run, so a vote's repair could carry the primary's thinking to the fallback model (#229).

## What Changes

- A run remembers the thinking blocks its fallback model wrote. Every other thinking block is dropped from a request to that model, whatever call it belongs to.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `model-resilience`: which thinking a request to the fallback model carries.

## Impact

- `platform-core`: `RunContext`, `ModelFallbackAdvisor`. No agent changes, and no request to a primary model changes.
