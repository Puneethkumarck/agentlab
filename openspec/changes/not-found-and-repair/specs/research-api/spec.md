## ADDED Requirements

### Requirement: Not found
`final_answer` SHALL accept `notAnswerable`, naming the part of the question the sources cannot answer. A run whose final answer carries it, and no answer text or citations, SHALL end with outcome `NOT_FOUND`: status 200, error code `AGL-RES-0005`, the run ID and the missing part, and no report.

#### Scenario: Partly answerable question
- **WHEN** a person asks "What is the population of Lisbon and the BTC/EUR rate?", and the model reads Lisbon's article, finds no BTC/EUR rate, and calls `final_answer` with `notAnswerable` "the BTC/EUR exchange rate"
- **THEN** the response is 200 `NOT_FOUND` with code `AGL-RES-0005`, the run ID, missing part "the BTC/EUR exchange rate", and no report

#### Scenario: Half answer beside not found
- **WHEN** `final_answer` carries both answer text and `notAnswerable`
- **THEN** validation rejects it

### Requirement: One repair of an invalid final answer
When a final answer fails validation, the model SHALL get one repair attempt in the same tool-calling loop: the `final_answer` result SHALL be an error with code `AGL-RES-0108`, the validation problems and what to change. If the next final answer also fails, the run SHALL end `INVALID_ANSWER` with `AGL-RES-0001`.

#### Scenario: Repaired answer
- **WHEN** the first final answer cites source 3 when only source 0 was fetched, and the second cites source 0
- **THEN** the model's second request carries the `AGL-RES-0108` result naming citation 3, and the response is 200 `ANSWERED`

#### Scenario: Answer stays invalid
- **WHEN** both final answers cite no source
- **THEN** the response is 200 `INVALID_ANSWER` with `AGL-RES-0001` and no report, after exactly two final answers

### Requirement: Malformed questions rejected before the model
A question that is empty, blank or longer than 2,000 characters SHALL get status 400 with the `ApiError` body and code `AGL-RES-0003`, and no model call SHALL be made.

#### Scenario: Oversized question
- **WHEN** the question has 2,001 characters
- **THEN** the response is 400 with code `AGL-RES-0003` naming the `question` field, and the model is never called
