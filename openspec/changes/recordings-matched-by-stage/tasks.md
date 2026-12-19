# Tasks

## 1. Recording

- [x] 1.1 `StageRequest` and `ModelRecording.requests`: the size rule, a file without stage data loads and is written without the field
- [x] 1.2 `AnthropicRecordingProxy.requests()`: stage data per kept reply, none when no request names a stage, refused when only some do

## 2. Replay

- [x] 2.1 The WireMock extension and `AnthropicStubs.replay` by stage, input and occurrence; many identical requests at once each get their own reply
- [x] 2.2 Unrecorded requests: the 400 and `failOnUnrecordedRequests()`
- [x] 2.3 `platform-core` integration test through `StageCaller`: other order, identical calls at once, edited prompt

## 3. News desk and docs

- [x] 3.1 The recorder stores the stage data; the business test base reports unrecorded requests; `RecordingsTest` keeps passing after a refresh
- [x] 3.2 `harness.md`'s recordings line and the news desk README
