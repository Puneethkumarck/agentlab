## 1. Platform: stage call and telemetry

- [x] 1.1 `StageInput` and the two headers in `StageCaller`; integration tests for the first call, the repair and the fallback, unit tests for the header value and for options that are not Anthropic's
- [x] 1.2 `agentlab.stage` on the chat span through an observation filter; unit tests with and without a stage
- [x] 1.3 `RunTelemetry.start` with a variant: run span and summary line; unit test, the existing summary test unchanged

## 2. Fixture days

- [x] 2.1 Quiet day 2026-02-13 and busy day 2026-02-20: captures with manifests, `FixtureDays`, README, corpus tests; the other days' tests pass unchanged

## 3. Domain

- [x] 3.1 `Variant`, `Category`, `Topic`, `DraftDigest`, `Digest`, `Story`, `DigestRun`, `DigestEngine`, and the exceptions for the request errors and the model failures
- [x] 3.2 `DraftDigest.problems`: unit tests for every rule in design D4

## 4. Engine

- [x] 4.1 Dependencies, `application.yml` (model IDs, prices, baseline limits), masking log config; the context starts in the integration test
- [x] 4.2 Prompts `relevance-rule/v1`, `ranking-rule/v1`, `baseline-system/v1`, `news-day/v1` and their rendering with fenced items; unit tests
- [x] 4.3 `StageOptionsFactory`, `DigestReply` with its mapper, `BaselineWorkflow`, `WorkflowDigestAdapter`; unit tests for the budget, the empty day and each `StageReply`

## 5. API

- [x] 5.1 `DigestHandler`, controller, request and response models, mapper, exception handler, `ErrorCodes`; controller tests for each outcome and request error
- [x] 5.2 `ERRORS.md` with its test

## 6. Business tests on scripted replies, and the stack

- [x] 6.1 Scripted business tests: answered, partial, repair, invalid twice, not found, step cap, budget, timeout, refusal, guard, injection fencing, outage, rejected request, request shape on both models, trace
- [x] 6.2 Dockerfile, compose service, compose tests in both agents; README and threat model

## 7. Recorder, up to the hand-off

- [x] 7.1 `RecordedScenario`, `RecordingCheck` and its schema report, with unit tests; `RecordModelReplies` and the Gradle task, compiled by the fast gate
- [x] 7.2 `harness.md`'s recording line names the news desk's task; hand off to the owner for the recording

## 8. After the recordings are committed

- [ ] 8.1 Business tests of the five scenarios replay the recordings; `RecordingsTest` scans them
- [ ] 8.2 Write what the recording showed (schema accepted, letter case, output tokens, cache use) into `platform-stage-output`'s purpose and the README
