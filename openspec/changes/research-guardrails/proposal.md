# Proposal

## Why

Issue #10. Agent 1 reads untrusted web text, and today its safety rests on one line of the system prompt. The Agent Engineering Standards require safety enforced in code: fetched text fenced as data (AG-P5), input and output guards around the model (AG-G3) that fail closed (AG-G4), PII and secrets masked before logs, traces, metrics and error messages (AG-G6), an audit log of guard decisions and budget stops (AG-G9), and a threat model that records the lethal trifecta (AG-G2, AG-G10).

## What Changes

- Every tool result, error results included, reaches the model inside a `<tool_result name="…">` fence, with `&`, `<` and `>` escaped, in the same style as the question's `<question>` fence. One shared fence function builds both. New prompt versions (system v5, question v3) say that both fences hold data.
- An input guard checks the raw question once, before the first model call: cheap code checks for injection markers and PII. An output guard checks every model reply (its text and its `final_answer` arguments) before any tool in it runs: PII and injection markers.
- A guard that refuses, throws or exceeds its timeout ends the run with the new outcome `GUARD_TRIPPED`. The response is 200 with code `AGL-RES-0010`, the run ID and no report. A guard trip wins over a recorded final answer.
- Every guard decision (passed, refused or failed) and every run stop is written to an audit log as one structured JSON event carrying the run ID. A refusal names the rule that matched, never the matched text.
- PII and secrets are masked in every log line and exception text, in observation key values (spans and the metrics derived from them), in meter tags, and in tool error messages. Spring AI's prompt, completion and tool-content capture are pinned off.
- `agents/research/THREAT-MODEL.md`: a one-page threat model.
- A business test feeds a Wikipedia page that carries injected instructions and a fence break-out, and asserts the answer, the tool calls made, and the escaped fence the model saw.

## Capabilities

### New Capabilities
- `guardrails`: fencing of untrusted text, input and output guards that fail closed, PII and secret masking, and the audit log, as shared platform behaviour.

### Modified Capabilities
- `research-api`: the `GUARD_TRIPPED` outcome and its code; tool results fenced like the question; the injection-page scenario.
- `run-budget`: every stop is audited with its run ID.

## Impact

- `platform-core`: new `guard`, `audit` and `masking` packages: the fence function, guards, the guard runner and advisor, the PII detector and masker, logback converters, observation and meter filters, and the audit log. `RunOutcome` gains `GUARD_TRIPPED`. `RunContext` records a guard trip and audits its stops. The build adds `logback-classic` as compile-only.
- `agents/research`: a fencing `ToolCallingManager` decorator, guard wiring in both loop adapters, `GuardrailsConfiguration`, the `research.guard.timeout` property, `logback-spring.xml`, prompt versions, the `ErrorCodes` and `ResearchMapper` additions, masked tool error messages, `ERRORS.md` and `THREAT-MODEL.md`. Business tests that parse tool results unwrap the fence.
