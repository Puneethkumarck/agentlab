## MODIFIED Requirements

### Requirement: Final answer tool
The final answer SHALL arrive through a `final_answer` tool whose input schema is generated from a record carrying only the answer text, citation indexes and the not-answerable part, as its top-level properties. Tool choice SHALL be `auto`, never forced.

#### Scenario: Run ends on final answer
- **WHEN** the model calls `final_answer` alone and the answer is valid
- **THEN** the loop ends without another model call, and the engine builds the outcome from the captured final answer and the run's sources

#### Scenario: Final answer schema
- **WHEN** the model is offered its tools
- **THEN** the `final_answer` input schema has exactly the properties `answer`, `citations` and `notAnswerable`

#### Scenario: Model ends without final answer
- **WHEN** the model replies with text and no `final_answer` call, and again after the repair reminder
- **THEN** the outcome is `INVALID_ANSWER` with code `AGL-RES-0001` and no report

### Requirement: Report validation
An answered report SHALL have non-blank answer text and at least one citation, and every citation SHALL point to a source fetched in the same run. A not-answerable final answer SHALL carry no answer text and no citations, and a missing part of at most 200 characters. A failure leads to the one repair, then to `INVALID_ANSWER`.

#### Scenario: Citation to an unfetched source
- **WHEN** the final answer cites source 3 and the run fetched one source, before and after the repair
- **THEN** validation fails both times and the outcome is `INVALID_ANSWER`

### Requirement: Errors have one shape
Every error response SHALL use the base standard's `ApiError` body with an `AGL-RES-NNNN` code: `AGL-RES-0001` invalid answer (on the 200 outcome), `AGL-RES-0002` model provider failure (500), `AGL-RES-0003` invalid request (400), `AGL-RES-0004` other internal failure (500), `AGL-RES-0005` not found (on the 200 outcome). A 500 SHALL carry only the status reason phrase as its message.

#### Scenario: Model provider fails
- **WHEN** the Anthropic API answers 500
- **THEN** the response is 500 with code `AGL-RES-0002` and message "Internal Server Error"

#### Scenario: Blank question
- **WHEN** a person posts a blank question
- **THEN** the response is 400 with code `AGL-RES-0003`, the field error, and no model call

## ADDED Requirements

### Requirement: Not found
`final_answer` SHALL accept `notAnswerable`, naming the part of the question the sources cannot answer. A run whose final answer carries it, and no answer text or citations, SHALL end with outcome `NOT_FOUND`: status 200, error code `AGL-RES-0005`, the run ID and the missing part, and no report.

#### Scenario: Partly answerable question
- **WHEN** a person asks "What is the population of Lisbon and the BTC/EUR rate?", and the model reads Lisbon's article, finds no BTC/EUR rate, and calls `final_answer` with `notAnswerable` "the BTC/EUR exchange rate"
- **THEN** the response is 200 `NOT_FOUND` with code `AGL-RES-0005`, the run ID, missing part "the BTC/EUR exchange rate", and no report

#### Scenario: Half answer beside not found
- **WHEN** `final_answer` carries both answer text and `notAnswerable`
- **THEN** validation rejects it

#### Scenario: Blank or long missing part
- **WHEN** `notAnswerable` is blank, or longer than 200 characters
- **THEN** a blank one counts as absent, and a long one fails validation

### Requirement: One repair of an invalid final answer
A run SHALL get one repair attempt, in the same tool-calling loop, when its final answer fails validation, when its `final_answer` arguments cannot be read, or when a reply ends with no tool call and no final answer. The repair SHALL be an error with code `AGL-RES-0108`, the problems and what to change. If the run's next answer also fails, it SHALL end `INVALID_ANSWER` with `AGL-RES-0001`.

#### Scenario: Repaired answer
- **WHEN** the first final answer cites source 3 when only source 0 was fetched, and the second cites source 0
- **THEN** the model's second request carries the `AGL-RES-0108` result naming citation 3, and the response is 200 `ANSWERED`

#### Scenario: Invalid final answer beside another tool call
- **WHEN** one turn calls `exchange_rate` and a `final_answer` citing source 3
- **THEN** the `final_answer` result is the `AGL-RES-0108` error, the rate result is kept, and the loop goes on

#### Scenario: Reply without a final answer
- **WHEN** the model ends its reply with text and no `final_answer` call
- **THEN** its next request ends with a user message carrying the `AGL-RES-0108` error "The reply ended without calling final_answer"

#### Scenario: Answer stays invalid
- **WHEN** both final answers cite no source
- **THEN** the response is 200 `INVALID_ANSWER` with `AGL-RES-0001` and no report, after exactly two final answers

### Requirement: Malformed questions rejected before the model
A question that is empty, blank or longer than 2,000 characters SHALL get status 400 with the `ApiError` body and code `AGL-RES-0003`, and no model call SHALL be made.

#### Scenario: Oversized question
- **WHEN** the question has 2,001 characters
- **THEN** the response is 400 with code `AGL-RES-0003` naming the `question` field, and the model is never called
