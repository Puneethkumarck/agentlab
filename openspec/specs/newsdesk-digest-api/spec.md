# newsdesk-digest-api Specification

## Purpose

The HTTP contract of the news desk: one request builds the digest of one UTC day and answers with an outcome, a run ID and, when there is one, the cited digest. A day that cannot be trusted is refused before any model call.

## Requirements

### Requirement: One request returns one digest
`POST /v1/digests` SHALL take a `date` (a UTC day), an optional `variant` and an optional `fresh` flag, and SHALL return 200 with the outcome, the run ID, `resumedFrom` (the earlier run's ID when the run resumed one), `stored`, `builtAt` and, when answered, the digest. `stored` SHALL be false and `builtAt` null unless the body is a stored result. Each story SHALL carry a category, one or more topics, a summary and its citations, each naming the item's number, feed, title and link. A request that names no variant SHALL get the chain.

#### Scenario: Ordinary day
- **WHEN** a client asks for 2026-02-10 and the model returns a valid digest
- **THEN** the body has outcome `ANSWERED`, no error code, the run ID, no feeds with a gap, and the stories with their citations' links

#### Scenario: Variant named
- **WHEN** a request names `baseline`
- **THEN** it gets the same digest shape, built in one model call

#### Scenario: No variant named
- **WHEN** a request names no variant
- **THEN** the run is a `chain` run

### Requirement: Request errors before any model call
A day not captured (`AGL-NWS-0200`), a day not ready yet (`AGL-NWS-0201`), a day with too many gaps (`AGL-NWS-0202`), an unknown variant (`AGL-NWS-0203`) and a request whose identical twin is still running (`AGL-NWS-0204`) SHALL be answered with the shared API error body and no model call. Not ready yet and still running SHALL be 409 and the others 400. Too many gaps SHALL name the feeds. A missing or malformed date SHALL be `AGL-NWS-0003`.

#### Scenario: Not captured
- **WHEN** a client asks for 2026-02-01
- **THEN** it gets 400 with `AGL-NWS-0200` and no model call is made

#### Scenario: Not ready yet
- **WHEN** a client asks for 2026-04-07
- **THEN** it gets 409 with `AGL-NWS-0201` and no model call is made

#### Scenario: Too many gaps
- **WHEN** a client asks for 2026-03-31
- **THEN** it gets 400 with `AGL-NWS-0202` naming `settlements` and `tollgate`, and no model call is made

#### Scenario: Unknown variant
- **WHEN** a request names a variant the news desk does not have
- **THEN** it gets 400 with `AGL-NWS-0203` and no model call is made

#### Scenario: No date
- **WHEN** a request has no date, or one that is not a date
- **THEN** it gets 400 with `AGL-NWS-0003`

#### Scenario: Still running
- **WHEN** a client sends the same request, fresh or not, while the first one runs and no result is stored for it
- **THEN** it gets 409 with `AGL-NWS-0204` and no model call is made

### Requirement: Feeds with a gap are listed by code
The body of an answered or "not found" run SHALL list the feeds that have a gap in the day, empty for a complete day. The model SHALL NOT be told about gaps.

#### Scenario: Partial day
- **WHEN** a client asks for 2026-03-10 and the run is answered
- **THEN** the body lists `authority` and `tollgate`, and the model request mentions no gap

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

### Requirement: Model outage
When the primary and the fallback model are both unavailable, the API SHALL return 503 with `AGL-NWS-0002` and the run ID. A model request the provider rejects SHALL be a 500 with `AGL-NWS-0004` and no internal detail.

#### Scenario: Both models down
- **WHEN** both models answer 503
- **THEN** the client gets 503 with `AGL-NWS-0002` and the run ID in `details.errors.runId`

#### Scenario: Rejected request
- **WHEN** the provider answers 400
- **THEN** the client gets 500 with `AGL-NWS-0004` after one model request

### Requirement: Every error has the shared body
Every error SHALL carry the shared error body, as JSON whatever the request accepts. A request with the wrong path, method or content type SHALL keep its own HTTP status and carry `AGL-NWS-0003`. A request that does not accept JSON SHALL be refused the same way, with 406, before a run starts. Any other failure SHALL be a 500 with `AGL-NWS-0004` and no internal detail.

#### Scenario: Another content type
- **WHEN** the body is sent as `text/plain`
- **THEN** the client gets 415 with `AGL-NWS-0003` and no run starts

#### Scenario: JSON not accepted
- **WHEN** a request accepts only `application/xml`
- **THEN** the client gets 406 with the JSON error body and `AGL-NWS-0003`, and no run starts

#### Scenario: Another error on a request that does not accept JSON
- **WHEN** a request with the wrong method accepts only `text/plain`
- **THEN** the client gets 405 with the JSON error body and `AGL-NWS-0003`

#### Scenario: Unexpected failure
- **WHEN** the run throws an exception no handler names
- **THEN** the client gets 500 with `AGL-NWS-0004` and no detail of the exception

### Requirement: Error codes are documented
`agents/newsdesk/ERRORS.md` SHALL document exactly the error codes the news desk sends.

#### Scenario: Code added
- **WHEN** a code is sent that `ERRORS.md` does not list
- **THEN** a unit test fails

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
- **THEN** it gets the stored digest, with `resumedFrom` null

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

### Requirement: The same request gets its stored result
A run that ends answered or "not found" SHALL have its result stored under its request key: the day with its items, the variant, the model and the prompt versions. The same request SHALL then get that result without a model call or a new run, with `stored` true, `builtAt` the time it was stored and `runId` the run that built it. No other outcome SHALL be stored, nor a result that any call to the fallback model helped build. A result that cannot be saved SHALL still be returned. A stored result that can no longer be read SHALL count as none.

#### Scenario: Asked again
- **WHEN** a client sends a request again after it was answered
- **THEN** it gets the same digest and run ID, marked stored with the time it was built, and no model call is made

#### Scenario: Nothing in scope
- **WHEN** a request that ended "not found" is sent again
- **THEN** it gets `NOT_FOUND` marked stored, and no model call is made

#### Scenario: Another prompt version
- **WHEN** a prompt version or the model changed since the result was stored
- **THEN** the request starts a new run

#### Scenario: Built with the fallback model
- **WHEN** the primary model was down for one stage, vote or worker of an answered run, and the client sends the request again
- **THEN** the first reader got the digest, and the second request starts a new run

#### Scenario: Partial day
- **WHEN** a client asks again for 2026-03-10
- **THEN** the stored result lists `authority` and `tollgate`

#### Scenario: A twin that ends first
- **WHEN** a request finds no stored result, and its twin stores one before the request holds the key
- **THEN** the request gets that result and calls no model

#### Scenario: Stored with a topic that is gone
- **WHEN** the stored result names a topic the digest no longer has
- **THEN** it is not returned, and the request starts a new run

### Requirement: Fresh replaces the stored result
A request marked `fresh` SHALL NOT read a stored result. When its run ends answered or "not found" without the fallback model, its result SHALL replace the stored one; otherwise the stored one SHALL stay. While it runs, the same request without `fresh` SHALL get the stored result.

#### Scenario: Built anew
- **WHEN** a fresh request is answered and the same request is then sent without `fresh`
- **THEN** the second gets the digest and run ID of the fresh one

#### Scenario: Fresh run that fails
- **WHEN** a fresh request ends `INVALID_ANSWER`, or answered with the fallback model's help
- **THEN** the same request without `fresh` still gets the earlier stored digest

#### Scenario: Asked during a fresh run
- **WHEN** a client sends a request with a stored result while a fresh run holds its key
- **THEN** it gets the stored result, not 409

### Requirement: Stored results are the news desk's own table
The table SHALL be created by Flyway from SQL kept in the news desk, in a schema and with a history table of its own, apart from the platform's. A row SHALL hold no feed title, link or teaser.

#### Scenario: Beside the checkpoints
- **WHEN** the news desk starts on an empty database
- **THEN** its table and history are in the schema `newsdesk`, and the platform's are in `agentlab_checkpoints`
