## MODIFIED Requirements

### Requirement: Errors have one shape
Every error response SHALL use the base standard's `ApiError` body with an `AGL-RES-NNNN` code: `AGL-RES-0001` invalid answer (on the 200 outcome), `AGL-RES-0002` model unavailable past the fallback (503), `AGL-RES-0003` invalid request (400), `AGL-RES-0004` other internal failure (500), `AGL-RES-0005` not found (on the 200 outcome). A 500 SHALL carry only the status reason phrase as its message. A request with the wrong path, method or content type SHALL keep its own HTTP status and carry `AGL-RES-0003`; an exception no handler names SHALL be a 500 with `AGL-RES-0004` and no detail of the exception.

#### Scenario: Model provider fails
- **WHEN** the Anthropic API answers 500 to every request for both models
- **THEN** the response is 503 with code `AGL-RES-0002`

#### Scenario: Model provider rejects the request
- **WHEN** the Anthropic API answers 400
- **THEN** the response is 500 with code `AGL-RES-0004` and message "Internal Server Error"

#### Scenario: Blank question
- **WHEN** a person posts a blank question
- **THEN** the response is 400 with code `AGL-RES-0003`, the field error, and no model call

#### Scenario: Another content type
- **WHEN** the body is sent as `text/plain`
- **THEN** the response is 415 with code `AGL-RES-0003`, and no run starts

#### Scenario: Unexpected failure
- **WHEN** the run throws an exception no handler names
- **THEN** the response is 500 with code `AGL-RES-0004` and nothing of the exception's message
