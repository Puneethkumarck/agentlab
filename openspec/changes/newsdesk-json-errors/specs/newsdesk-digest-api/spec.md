## MODIFIED Requirements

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
