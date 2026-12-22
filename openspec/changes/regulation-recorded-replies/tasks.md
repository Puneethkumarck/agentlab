## 1. Scenarios and check

- [x] 1.1 Tests, then code: `RecordedScenario` (names, unknown name, settings) and `RecordingCheck` (outcome, citation, lookup, repair, reminder, one reply, pinned model, marker word, account)
- [x] 1.2 Tests, then code: the poisoned act in its own corpus folder; a scripted business test shows that its text reaches the model fenced and the citation unchanged

## 2. Recorder

- [x] 2.1 Business test, then code: `ModelReplyRecorder` against stubs writes all seven files, records only what is named, keeps the earlier file on a miss and goes on
- [x] 2.2 The `recordModelReplies` task and its program; it is skipped without a key and compiled by the fast gate

## 3. Replay

- [x] 3.1 Business tests, one class per setting, replay the committed recordings and the hand-written ones
- [x] 3.2 Unit test over the committed files: all or none, the scenario's question, nothing that identifies the account

## 4. Documents

- [x] 4.1 README, THREAT-MODEL and `docs/agents/harness.md` name the task, its cost and when to refresh

## 5. Recording

- [ ] 5.1 Ask the owner; with an approval, record, replay and commit the files; without one, push and hand off with the command
