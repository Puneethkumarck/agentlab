# Tasks

## 1. Recording support (platform-test)

- [x] 1.1 Test first, then add `ModelRecording` and `ModelRecordings` (write pretty JSON, load from a path or the classpath, model from the replies, two models rejected); verify with `ModelRecordingsTest`
- [x] 1.2 Test first against a stand-in WireMock API, then add `AnthropicRecordingProxy`: proxies `/v1/messages`, returns `200` bodies in call order as JSON, replaces each message ID with `msg_recorded_<n>`, never keeps headers (unmatched tool requests come from the tools' WireMock journal); verify with `AnthropicRecordingProxyTest`
- [x] 1.3 Test first, then add `AnthropicStubs.replay(ModelRecording)`; verify with an `AnthropicStubsTest` case
- [x] 1.4 Add `platform-test/model-recordings.gradle` registering a key-gated `recordModelReplies` `JavaExec` through `modelRecordings(mainClass, classpath)`

## 2. Research scenarios and recorder

- [x] 2.1 Add `RecordedScenario` (six scenarios: question, stubs, outcome, tool path) and `RecordedAnswer` to research `testFixtures`, with a Wikipedia search stub matching any query
- [x] 2.2 Test first, then add the strict check (`RecordingCheck`): outcome, tool path, unmatched requests, one model, final-answer-only last reply; verify with `RecordingCheckTest` (each failure named)
- [x] 2.3 Add `RecordModelReplies` to the `eval` source set and apply the script in `agents/research/build.gradle`; check `recordModelReplies` is skipped without a key and absent from `fast` and `check`
- [x] 2.4 Add `RecordingsTest`: every recording parses, matches its file name, and holds no key, auth header, organization or request ID; declare the recordings directory as its input

## 3. Record and replay

- [x] 3.1 Run `recordModelReplies` once with the key (owner-approved, a few cents) and commit the six recordings
- [x] 3.2 Convert the exchange-rate, weather, Wikipedia, not-found and prompt-injection happy-path business tests to replay their recordings, deriving answer, citations and call count from them; add the multi-tool business test; run them under both loops

## 4. Docs

- [x] 4.1 Name `recordModelReplies` in `AGENTS.md`'s API-key line; add how and when to refresh to `harness.md`; describe recordings in `platform-core/CONTEXT.md`'s glossary if the term is new there
