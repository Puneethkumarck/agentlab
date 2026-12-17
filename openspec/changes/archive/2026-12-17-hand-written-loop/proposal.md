# Proposal

## Why

Issue #9: the owner wants to compare the framework loop with a short hand-written loop on the same questions (AG-H5). Today agent 1 has only the framework loop. A config property must pick the engine, with the same stop rules, repair and outcomes under both, and every business scenario must pass under both.

## What Changes

- `research.loop` (`framework` by default, or `hand-written`) picks the active `ResearchEngine` in one configuration class.
- New `HandWrittenLoopResearchAdapter`: calls `ChatClient` directly with tool-calling advisor auto-registration off, passes each `AssistantMessage` back unchanged, runs tools through the shared `ToolCallingManager` bean (so repair, tool error codes and unknown tools behave as in the framework loop), reminds once when a reply ends without `final_answer`, and applies the run package's stop rules itself.
- Prompt assembly and outcome resolution move out of `FrameworkLoopResearchAdapter` into shared package-private classes, so both engines build the same request and resolve the run the same way.
- `platform-core` exposes how a model reply becomes a `Step` and a token count (`ModelReplies`), which `RunBudgetAdvisor` and the hand-written loop both use.
- The research module's `check` also runs the whole business suite with `research.loop=hand-written`.

## Capabilities

### New Capabilities
<!-- none -->

### Modified Capabilities
- `research-api`: the engine is chosen by `research.loop`, and every outcome is reached the same way under both loops.
- `run-budget`: a reply's step and tokens are derived by one shared platform function that any loop can call.

## Impact

- `platform-core`: new `ModelReplies`; `RunBudgetAdvisor` uses it.
- `agents/research`: `ResearchProperties.Loop`, engine selection configuration, the new adapter, shared prompt and outcome classes, `application.yml`, `build.gradle` (second business-test run).
