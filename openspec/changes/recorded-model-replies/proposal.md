# Proposal

## Why

ADR-0001 and AG-X6 say business tests replay model replies recorded from the real provider, refreshed only by an explicit key-gated task and committed with the model ID and date. Today every Anthropic reply in research's business tests is hand-built JSON (`AnthropicStubs.toolUse`, `endTurn`). A hand-built reply tests our parsing against what we think the Messages API sends, not against what it sends: real replies carry thinking blocks, their own usage, `stop_details` and fields we have not met. Issue #78 records the happy paths from the real model and keeps scripting the stop and fault paths, which a real model cannot be made to produce on demand (the usual cassette pattern; owner's decision through the advisor, 2026-12-18).

## What Changes

- `platform-test` gains model recordings: a recording file (scenario, model ID from the replies, date, question, raw `/v1/messages` response bodies), a WireMock proxy that captures those bodies from the real API and scrubs what identifies the account, and replay through `AnthropicStubs`.
- `platform-test` gains a Gradle script an agent applies to register `recordModelReplies`: a `JavaExec` that runs only when invoked, is skipped without `ANTHROPIC_API_KEY`, and is part of neither gate (AG-X6, AG-E12).
- Research defines six recorded scenarios: exchange rate, weather, Wikipedia search and page, a multi-tool answer, a not-found answer and the poisoned page. Each sets up the existing tool stubs under the fixed test clock. The recorder fails a scenario, and writes nothing for it, unless the run reaches its expected outcome along its expected tool path, with every tool request matched, every reply from the pinned model, and no repair or reminder turn.
- The matching business tests replay the recordings in sequence under both loops. The expected answer text, citations and number of model calls come from the recording; the sources come from the fixtures. Request-shape tests and every stop and fault path stay scripted.
- One paid recording run commits the six recordings. `AGENTS.md` names the refresh task beside the eval task as a use of the API key; `harness.md` says how and when to refresh.

## Capabilities

### New Capabilities

- `model-recordings`: recording files, capture and scrubbing of real replies, replay, and the key-gated refresh task (`platform-test`).
- `research-recorded-replies`: research's recorded scenarios, the recorder's strict success check, and the business tests that replay them.

### Modified Capabilities

None. `model-test-support`'s scripted conversations stay as they are; replay builds on them.

## Impact

- `platform-test`: new `com.agentlab.platform.test.recording` package (`ModelRecording`, `ModelRecordings`, `AnthropicRecordingProxy`), `AnthropicStubs` replay overload, `model-recordings.gradle`.
- `agents/research`: `build.gradle` applies the script; a recorder program in the `eval` source set; `RecordedScenario` in `testFixtures`; recordings under `src/businessTest/resources/recordings/`; the business tests for the six scenarios; a test that scans the recordings for secrets.
- `AGENTS.md` (the API key line), `docs/agents/harness.md` (how to refresh recordings).
- Out of scope: the ADR-0001 and AG-X6 wording on scripted stop paths (#79, `ready-for-human`).
