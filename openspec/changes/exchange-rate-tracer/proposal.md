# Proposal

## Why

Nothing yet proves an agent can answer a question end to end on the platform. Issue #4 (parent #1) is the tracer bullet: one exchange-rate question through every layer, with a cited source built by code. It also settles the day-0 question of how Spring AI 2.1's framework loop ends when the model calls `final_answer`.

## What Changes

- `platform-core`: the first run-package types (`RunId`, `RunOutcome`) and a prompt registry that loads versioned prompt resources by ID and version.
- `platform-test`: a scripted `ChatModel` fake, and WireMock support on a dynamic port with scripted Anthropic Messages API conversations whose requests can be read back.
- `agents/research`:
  - domain records (question, research report, source, citation, result), the `ResearchEngine` port, report validation, and the exchange-rate tool logic, rate and conversion arithmetic included;
  - the framework-loop engine adapter with the `exchange_rate` and `final_answer` tools; `final_answer` is `returnDirect`, which ends the loop;
  - a Frankfurter HTTP adapter;
  - `POST /v1/questions` returning the outcome, run ID and report;
  - `CHAT_MODEL` picking the chat provider, Anthropic `claude-opus-5-5` by default, with explicit `max_tokens`, effort and tool choice `auto`;
  - the versioned system prompt `research-system` v1.
- Build: a `businessTest` suite (Testing Standards' fourth tier), run by `make check`.

## Capabilities

### New Capabilities
- `research-api`: asking the research assistant a question over HTTP and getting a typed outcome, run ID and cited research report.
- `prompt-registry`: loading versioned prompts by ID and version and recording which version a run used.
- `model-test-support`: scripted model conversations for tests, without a paid API.

### Modified Capabilities

None.

## Impact

- New code in all three modules and a new test suite in the root build.
- Out of scope, each its own issue: not found and repair (#7), run budget and stop rules (#8), the hand-written loop (#9), tool error results and the Wikipedia and weather tools (#5, #6).
