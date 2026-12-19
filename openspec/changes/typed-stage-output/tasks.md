## 1. Reading replies

- [x] 1.1 `ModelReplies.cutOff` with its unit test, and `AnthropicStubs.cutOff` with its test
- [x] 1.2 `GuardAdvisor.written` adds the decoded strings of a JSON reply; unit tests for escaped personal data and a clean reply

## 2. Stage call

- [x] 2.1 `StageOutput`: schema from the record, reading a reply into a value or its problems; unit tests
- [x] 2.2 `StageCaller` and `StageReply` with the repair prompt `stage-repair/v1`; unit tests against a scripted model for each result, the run's steps, and refused options

## 3. On the wire

- [x] 3.1 Integration tests with the platform's own model wiring against stubbed Anthropic replies: request shape, repair, cut-off, empty, refusal, guard, fallback with repair, both models down

## 4. Record the decision

- [x] 4.1 Terms in `platform-core/CONTEXT.md`, the decision's pointer where later tickets read it, and a comment on #93 (what its recording must show) and #90 (parallel switch to the fallback)
- [x] 4.2 Delete the probe code; run the fast gate
