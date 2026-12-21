## ADDED Requirements

### Requirement: The same request gets its stored result
A run that ends answered or "not found" SHALL have its result stored under its request key: the day with its items, the variant, the model and the prompt versions. The same request SHALL then get that result without a model call or a new run, with `stored` true, `builtAt` the time it was stored and `runId` the run that built it. No other outcome SHALL be stored, nor a result that any call to the fallback model helped build. A result that cannot be saved SHALL still be returned.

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

## MODIFIED Requirements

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
