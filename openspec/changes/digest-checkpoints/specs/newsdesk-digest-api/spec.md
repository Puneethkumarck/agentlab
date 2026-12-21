## ADDED Requirements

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

## MODIFIED Requirements

### Requirement: One request returns one digest
`POST /v1/digests` SHALL take a `date` (a UTC day), an optional `variant` and an optional `fresh` flag, and SHALL return 200 with the outcome, the run ID, `resumedFrom` (the earlier run's ID when the run resumed one) and, when answered, the digest. Each story SHALL carry a category, one or more topics, a summary and its citations, each naming the item's number, feed, title and link. A request that names no variant SHALL get the chain.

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
- **WHEN** a client sends the same request, fresh or not, while the first one runs
- **THEN** it gets 409 with `AGL-NWS-0204` and no model call is made
