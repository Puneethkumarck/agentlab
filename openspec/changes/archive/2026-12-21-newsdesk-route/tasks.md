## 1. Domain

- [x] 1.1 `Variant.ROUTE`; the check of one written story and its join into `Writing`, with a unit test for every rule

## 2. Engine

- [x] 2.1 `select` and `group` move to `StoryPlanner`, used by the chain; the chain's tests pass unchanged
- [x] 2.2 The writer's prompt, the four guides and their rendering; unit tests for the shared rules, the fence, the guide per category, the versions, and no example from a fixture day
- [x] 2.3 `StoryReply`, its mapping, `RouteWorkflow`, limits in `application.yml`; unit tests for each way a run ends

## 3. Scripted business tests

- [x] 3.1 Route tests: stages, inputs and categories of a mixed day, the chain's planning requests, repair and invalid per stage, nothing selected, exact count, fencing, request shape, trace per writer
- [x] 3.2 Resume between two writers, after a timeout and after an outage

## 4. Documentation

- [x] 4.1 README, ERRORS, CONTEXT, THREAT-MODEL, the root README and the variants picture

## 5. Eval and recorder, up to the hand-off

- [x] 5.1 The route's scenarios, the stages derived from the digest, with unit tests
- [x] 5.2 Paid fixture-day eval for the route (cap $3); its row and its README lines
- [x] 5.3 Hand off to the owner for the recording

## 6. After the recordings are committed

- [x] 6.1 Business tests replay the five route recordings; `RecordingsTest` again requires one file per scenario
- [x] 6.2 What the recording showed, in the README
