## Why

Agent 1 gets its typed answer through a `final_answer` tool. Agent 2 is a workflow (ADR-0003): its stages offer no tools, so they need another way to return a record that code validates, with the one repair AG-S3 asks for (#89). Every later stage follows what is decided here, so the decision and the options it rejects are recorded in the main spec.

## What Changes

- A stage calls the model through `StageCaller` in `platform-core`. It asks for **native structured output** (`output_config.format` on Anthropic) with a schema generated from a Java record, validates the reply against that schema and the stage's own rules, and on a miss calls the model once more with what was wrong.
- The result is typed: the valid record, the problems left after the repair, or the outcome that stopped the run.
- A reply cut off at the output limit is recognised (`ModelReplies.cutOff`) and treated as invalid, never parsed.
- The output guard also checks the decoded strings of a reply that is JSON, as it already does for the final-answer tool's arguments.
- The repair message is a versioned prompt shipped with `platform-core` (`stage-repair/v1`).

Not in this change: how a run is marked as a workflow (#90), the state machine and the digest stage (#93), recordings.

## Capabilities

### New Capabilities

- `platform-stage-output`: how a workflow stage with no tools returns typed, validated output with one repair, and which other ways were rejected.

### Modified Capabilities

- `platform-guardrails`: the output guard checks the decoded strings of a JSON reply.

## Impact

- `platform-core`: new package `stage`, `ModelReplies.cutOff`, `GuardAdvisor.written`, one prompt resource.
- `platform-test`: an Anthropic stub for a cut-off reply.
- No agent changes behaviour: no agent calls `StageCaller` yet, and research's replies are not JSON text.
