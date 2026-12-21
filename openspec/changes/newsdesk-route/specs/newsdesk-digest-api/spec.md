## MODIFIED Requirements

### Requirement: Nothing in scope is "not found"
A day with no items SHALL end `NOT_FOUND` without a model call. A day whose items are all out of scope SHALL end `NOT_FOUND`, in the chain and the route without a call after its first stage. Both SHALL carry `AGL-NWS-0005`, the run ID and no digest.

#### Scenario: Empty day
- **WHEN** a client asks for 2026-02-03
- **THEN** the run ends `NOT_FOUND`, is traced, and no model call is made

#### Scenario: Quiet day
- **WHEN** a client asks for 2026-02-13 and the model selects no item
- **THEN** the run ends `NOT_FOUND` after one model call

#### Scenario: Quiet day in the route
- **WHEN** a client asks for the route digest of 2026-02-13 and `select` returns no item
- **THEN** the run ends `NOT_FOUND` after one model call, and no writer is called

### Requirement: Invalid answers name the stage
A stage still invalid after its one repair SHALL end the run `INVALID_ANSWER` with `AGL-NWS-0001`, the run ID and the stage's name.

#### Scenario: Invalid twice
- **WHEN** both baseline replies cite an item the day does not have
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `digest` and no digest, after two model calls

#### Scenario: A later stage
- **WHEN** the chain's `group` stage is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER` and the stage `group`, after three model calls

#### Scenario: One of the writers
- **WHEN** the route's writer of a business story is invalid twice
- **THEN** the body has outcome `INVALID_ANSWER`, the stage `write-business` and no digest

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
