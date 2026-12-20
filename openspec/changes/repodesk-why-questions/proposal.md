## Why

Asked how many steps a run may have "and why", the agent described the comment beside the setting and missed the recorded reason (#211). And both misses of the last eval have four sentences in the plain part, where at most three are allowed; only the prompt asked for it.

## What Changes

- Prompt v13: a "why" question asks for the problem or the decision behind it. The model looks in the README and the decision records of that part, then once in issues and pull requests. With no recorded reason it says so and answers the rest.
- Code moves what comes after the third sentence of the plain part to the start of the details. No step is used for it.
- Two eval cases: a reason that is recorded away from the setting, and a value without a recorded reason.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: the plain part is cut at three sentences; what a "why" question gets.

## Impact

`agents/repodesk`: `Sentences`, `AnswerRun`, prompt v13, eval cases, README. No ADR changes.
