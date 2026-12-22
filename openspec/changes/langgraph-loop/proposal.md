## Why

The regulation agent's fourth variant, `langgraph`, runs the loop of `graph` on LangGraph4j, to learn the framework and to compare engines (agent ADR-0004, #309). This first step makes it answer questions and proves that only the engine differs. Saving a run comes next (#311), so the state between steps already has to survive the library's serializer.

## What Changes

- `REGULATION_VARIANT=langgraph` answers with the prompt, tools, limits, guards and citation checks of `graph`. The default stays `graph`.
- The loop is drawn as a graph with two steps, "ask the model" and "run the lookups". Every model call goes through the same advisors, and every lookup through the same tool manager, as in `graph`.
- The model's reasoning and its signatures stay whole between steps. The library's own serializer drops them.
- The shared architecture rules keep LangGraph4j, like Spring AI, out of the domain and the application layer.
- The free part of the eval knows the variant and grades it by the path rules of `graph`. The committed comparison stays one of three variants until #317.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-answers`: a fourth variant, and what it shares with `graph`.
- `regulation-evals`: path rules for `langgraph`; which variants the comparison takes.
- `architecture-rules`: LangGraph4j belongs in infrastructure.

## Impact

- `agents/regulation`: engine, settings, eval support code, README. `platform-test`: one architecture rule.
- New libraries: `langgraph4j-core` and `langgraph4j-spring-ai` 1.9.15 (MIT), with `async-generator`. No Postgres saver yet.
- No change to the API, the database or the other variants. No paid run.
