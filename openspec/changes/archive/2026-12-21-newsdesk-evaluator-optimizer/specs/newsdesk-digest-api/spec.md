## MODIFIED Requirements

### Requirement: Nothing in scope is "not found"
A day with no items SHALL end `NOT_FOUND` without a model call. A day whose items are all out of scope SHALL end `NOT_FOUND`, in every variant without a call after its first stage. Both SHALL carry `AGL-NWS-0005`, the run ID and no digest.

#### Scenario: Empty day
- **WHEN** a client asks for 2026-02-03
- **THEN** the run ends `NOT_FOUND`, is traced, and no model call is made

#### Scenario: Quiet day
- **WHEN** a client asks for 2026-02-13 and the model selects no item
- **THEN** the run ends `NOT_FOUND` after one model call

#### Scenario: Quiet day in the route
- **WHEN** a client asks for the route digest of 2026-02-13 and `select` returns no item
- **THEN** the run ends `NOT_FOUND` after one model call, and no writer is called

#### Scenario: Quiet day in the parallel variant
- **WHEN** no item of 2026-02-13 gets two votes
- **THEN** the run ends `NOT_FOUND` after twelve model calls

#### Scenario: Quiet day for the orchestrator
- **WHEN** a client asks for the orchestrator-workers digest of 2026-02-13 and `plan` returns no story
- **THEN** the run ends `NOT_FOUND` after one model call, and no worker starts

#### Scenario: Quiet day for the evaluator-optimizer
- **WHEN** a client asks for its digest of 2026-02-13 and the draft has no story
- **THEN** the run ends `NOT_FOUND` after one model call, and the editor is not called

### Requirement: Bounded runs end with their outcome
A run SHALL be bounded by the variant's step cap, timeout and a token budget that grows with the day's number of items. The step cap SHALL be the variant's designed number of calls plus one repair for each; for the parallel variant it SHALL be three per item of the day, plus its two later stages, plus a configured number of repairs. For a resumed run of the parallel, the orchestrator-workers or the evaluator-optimizer variant it SHALL also have the earlier calls whose answers it cannot reuse. A run stopped by one of them, by the output guard or by a refusal SHALL return 200 with that outcome, its error code and the run ID, and no digest. A reply that crosses the token budget SHALL end the run so even when it is valid.

#### Scenario: Step cap
- **WHEN** the step cap is 1 and the first reply needs a repair
- **THEN** the run ends `STEP_LIMIT` with `AGL-NWS-0006` and no digest

#### Scenario: Token budget
- **WHEN** a valid reply crosses the day's token budget
- **THEN** the run ends `BUDGET_EXHAUSTED` with `AGL-NWS-0007` and no digest

#### Scenario: Timeout
- **WHEN** the model's reply outlasts the timeout
- **THEN** the run ends `TIMEOUT` with `AGL-NWS-0008` and no digest

#### Scenario: Refusal
- **WHEN** the model refuses
- **THEN** the run ends `MODEL_REFUSED` with `AGL-NWS-0011`, with no repair and no fallback

#### Scenario: Full day of votes
- **WHEN** a parallel run starts on a day of 150 items with 30 repairs configured
- **THEN** its step cap is 482

#### Scenario: Failed worker
- **WHEN** a worker of the orchestrator-workers variant is refused
- **THEN** the run ends `MODEL_REFUSED` with `AGL-NWS-0011`, its own run ID and no digest

#### Scenario: Budget hit in the loop
- **WHEN** a valid draft exists and the next review crosses the token budget
- **THEN** the run ends `BUDGET_EXHAUSTED` with no digest

### Requirement: Invalid answers name the stage
A stage still invalid after its one repair, except a vote, SHALL end the run `INVALID_ANSWER` with `AGL-NWS-0001`, the run ID and the stage's name. A parallel run in which more than one vote in ten failed SHALL end the same way, naming the stage `vote`.

#### Scenario: Invalid twice
- **WHEN** both baseline replies cite an item the day does not have
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `digest` and no digest, after two model calls

#### Scenario: A later stage
- **WHEN** the chain's `group` stage is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER` and the stage `group`, after three model calls

#### Scenario: One of the writers
- **WHEN** the route's writer of a business story is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `write-business` and no digest

#### Scenario: Too many failed votes
- **WHEN** two of the twelve votes on a day of four items fail
- **THEN** the body has outcome `INVALID_ANSWER` and the stage `vote`

#### Scenario: One of the workers
- **WHEN** a worker is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `write-story` and no digest

#### Scenario: The editor
- **WHEN** a review is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `edit` and no digest

### Requirement: The same request resumes an unfinished run
A request for the same day, items and variant, under the same model and prompt versions, SHALL resume a run that ended by timeout, model outage or crash, and SHALL name that run in `resumedFrom`. A request marked `fresh` SHALL run whole and name no earlier run.

#### Scenario: After a timeout
- **WHEN** a chain run ends `TIMEOUT` after its second stage and the client sends the request again
- **THEN** only the third stage calls the model, the digest is answered, and `resumedFrom` is the first run's ID

#### Scenario: After a model outage
- **WHEN** a chain run gets 503 at its second stage and the client sends the request again
- **THEN** the first stage is not asked again and `resumedFrom` names the run of the 503

#### Scenario: Fresh
- **WHEN** a client sends the request again marked `fresh`
- **THEN** every stage calls the model and `resumedFrom` is null

#### Scenario: After an answer
- **WHEN** a client sends the request again after it was answered
- **THEN** the run is whole and `resumedFrom` is null

#### Scenario: Between two writers
- **WHEN** a route run of three stories stops by timeout or model outage after its first story was written, and the client sends the request again
- **THEN** only the writers of the second and the third story call the model, the digest holds all three stories, and `resumedFrom` names the first run

#### Scenario: Halfway through the votes
- **WHEN** a parallel run stops by a model outage after some votes were answered, and the client sends the request again
- **THEN** only the missing votes, `group` and `write` call the model

#### Scenario: Votes of the fallback model are asked again
- **WHEN** a parallel run moved to the fallback model, answered votes there, ended by a model outage and is sent again
- **THEN** those votes are asked again without using up the steps the rest of the day needs, and the digest is answered

#### Scenario: Between the workers
- **WHEN** an orchestrator-workers run of three stories stops by timeout or model outage after one was written, and the client sends the request again
- **THEN** only the workers of the other two call the model, the digest holds all three, and `resumedFrom` names the first run

#### Scenario: A worker that cannot be resumed
- **WHEN** a worker is refused after another one finished, and the client sends the request again
- **THEN** the run is whole and `resumedFrom` is null

#### Scenario: Workers of the fallback model
- **WHEN** an orchestrator-workers run moved to the fallback model, wrote stories there, ended by a model outage and is sent again
- **THEN** the plan and those stories are asked again without using up the steps the run needs, and the digest is answered

#### Scenario: In the loop
- **WHEN** an evaluator-optimizer run stops by a model outage at its second review, and the client sends the request again
- **THEN** the first draft, its review and the rewrite are not asked again, and the digest is answered
