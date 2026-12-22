## MODIFIED Requirements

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
