## Why

Every message without a mention is screened by Jev, with a prompt nobody has measured (ADR-0006). The owner cannot say how often the agent interrupts a channel or misses a question.

## What Changes

- 40 short channel messages are drafted, and the cases of #141 to ignore or offer on are added: 47 in all. Case 20 stays out, since code drops bots before Jev.
- A local task, `screeningEval`, gives each to the screener the agent runs and scores the decision alone. Two bars: no message to ignore is answered, and at most 1 in 20 of them gets an offer. A run in which a message got no decision does not pass.
- The table shows missed questions, what happened to messages to offer on, the cost per message, and each wrong decision with its probabilities.
- Each decision is saved, so corrected labels are scored again without a call.
- When Jev misses a bar after tuning, the same messages run on `claude-haiku-5-5`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-evals`: adds the eval of the screening.

## Impact

`agents/repodesk`: messages and results in `evals`, classes in `testFixtures` and the `eval` source set, a Gradle task, tests, the README, and a new version of the screening prompt if tuning needs one. No change to `platform-eval` or to the nightly workflow.
