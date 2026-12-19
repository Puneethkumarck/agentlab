# Proposal

## Why

Recorded replies are replayed strictly in order. That breaks once a variant makes parallel calls, which finish in any order, and the parallel variant's three votes on one item send identical requests (issue #92, spec #86).

## What Changes

- A recording can also hold, for each reply, the stage that asked and the input it was given, read from the `X-Stage` and `X-Stage-Input` headers that #93's stages send.
- Such a recording is replayed by stage, input and occurrence, whatever order the requests arrive in and whatever the prompt says.
- A request with no recorded reply fails the test with a message naming its stage and input.
- The news desk's recorder stores the stage data from its next refresh on.

Out of scope: refreshing any recording (the owner's step) and the parallel variant itself.

## Capabilities

### New Capabilities

### Modified Capabilities
- `model-recordings`: the file can hold stage data, and a recording that does is replayed by it.
- `newsdesk-recorded-replies`: the recorder stores the stage data, and an unrecorded request fails the test.

## Impact

- `platform-test`: `ModelRecording`, `AnthropicRecordingProxy`, `AnthropicStubs`, `SharedWireMock`, and a WireMock extension.
- `agents/newsdesk`: its recorder and the business tests' base class. The eleven committed recordings are not changed and replay in order as before.
- No production code changes.
