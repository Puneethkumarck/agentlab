## Why

`MentionBusinessTest.shouldOnlyAcknowledgeOtherMessages` failed once in a full gate: the stand-in for Slack logged the ⏳ reaction before the acknowledgement the agent had sent first (#175). The two arrive on different threads of the stand-in, so every test that compares the whole log can fail this way.

## What Changes

- Before `StandInSlack` logs a Web API call, it reads everything the agent sent over the WebSocket before that call.
- A test can hold back the thread that reads the WebSocket, and can make the agent finish the work on an event before it goes on.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

None: only test fixtures change. That the agent acknowledges first is already in `repodesk-slack-mentions`.

## Impact

`agents/repodesk/src/testFixtures` (`StandInSlack`, `SlackSocketServer`, `WorkThreads`, and the new `SlackCaller`, a small client for the stand-in's own test), a new integration test of the stand-in and one business test. No production code.
