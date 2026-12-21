## 1. Platform

- [x] 1.1 A checkpoint names the model of its own call; a test with a reply that lands after the switch
- [x] 1.2 `StageCaller.vote`: a refusal is an invalid vote, and each vote has its own checkpoint; tests for refusal, repair, guard and resume; the tests of ordinary refusals stay as they are

## 2. Domain

- [x] 2.1 `Variant.PARALLEL`; `Votes` with the majority and the failure limit; a unit test for every rule

## 3. Engine

- [x] 3.1 `FanOut` with its cap; tests for the peak, the order of results, a failure and the trace context
- [x] 3.2 `write` moves to `StoryWriter`; the chain's tests pass unchanged
- [x] 3.3 The vote's prompts, `ParallelWorkflow`, limits and cap in `application.yml`; unit tests for each way a run ends, the step cap and the token budget included

## 4. Scripted business tests

- [x] 4.1 Majority, failed votes under and over the limit, nothing in scope, exact count, fencing, request shape, trace
- [x] 4.2 Resume halfway through the votes, after an outage and after a timeout

## 5. Documentation

- [x] 5.1 README, ERRORS, CONTEXT, THREAT-MODEL, the root README, the platform glossary and the variants picture

## 6. Eval and recording

- [x] 6.1 The variant's scenarios and expected calls, with unit tests
- [x] 6.2 Paid fixture-day eval (cap $3); its row and its README lines
- [x] 6.3 The recording, approved by the owner on 2026-12-21; business tests replay it; what it showed, in the README
