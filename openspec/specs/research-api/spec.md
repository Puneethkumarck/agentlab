# research-api Specification

## Purpose

Lets a person ask the research assistant one question over HTTP and get a typed run outcome, the run ID and, when answered, a research report whose facts cite sources fetched by code during that run.

## Requirements

### Requirement: Ask a question
`POST /v1/questions` with a question SHALL run the research engine once and return 200 with the run outcome, the run ID, no error code when answered, and the research report when answered.

#### Scenario: Exchange-rate question answered
- **WHEN** a person posts "What is 100 NOK in EUR today?" and the model calls `exchange_rate` then `final_answer` citing source 0
- **THEN** the response is 200 with outcome `ANSWERED`, a run ID, no error code, and a report whose answer cites source 0

### Requirement: Sources are built by code
Each source SHALL be created by code from a tool result during the run, never from model output. An exchange-rate source SHALL carry the provider it was fetched from, the currency pair, the rate, the rate date and the fetch time.

#### Scenario: Frankfurter source
- **WHEN** the `exchange_rate` tool fetches the NOK/EUR rate from Frankfurter
- **THEN** the report's source 0 holds the provider, pair NOK/EUR, Frankfurter's rate and rate date, and the time the tool fetched it

### Requirement: Conversion runs in code
The `exchange_rate` tool SHALL compute any amount conversion in domain code and return the converted amount to the model.

#### Scenario: Amount converted
- **WHEN** the tool is asked for 100 NOK in EUR at rate 0.0851
- **THEN** it returns 8.51 EUR, rounded to the quote currency's minor unit

#### Scenario: Unknown currency code
- **WHEN** the tool is asked for a currency that is not an ISO 4217 code
- **THEN** the lookup fails with an unknown-currency error and no rate is fetched

### Requirement: Final answer tool
The final answer SHALL arrive through a `final_answer` tool whose input schema is generated from a record carrying only the answer text and citation indexes, as its top-level properties. Tool choice SHALL be `auto`, never forced.

#### Scenario: Run ends on final answer
- **WHEN** the model calls `final_answer`
- **THEN** the loop ends without another model call, and the engine builds the report from the captured final answer and the run's sources

#### Scenario: Final answer schema
- **WHEN** the model is offered its tools
- **THEN** the `final_answer` input schema has exactly the properties `answer` and `citations`

#### Scenario: Model ends without final answer
- **WHEN** the model replies with text and no `final_answer` call
- **THEN** the outcome is `INVALID_ANSWER` with code `AGL-RES-0001` and no report

### Requirement: Report validation
An answered report SHALL have non-blank answer text and at least one citation, and every citation SHALL point to a source fetched in the same run; otherwise the outcome is `INVALID_ANSWER`.

#### Scenario: Citation to an unfetched source
- **WHEN** the final answer cites source 3 and the run fetched one source
- **THEN** validation fails and the outcome is `INVALID_ANSWER`

### Requirement: Model request shape
Every model request SHALL carry the selected provider's pinned model ID and `max_tokens`, and SHALL NOT carry `temperature`, `top_p` or `top_k`. Requests to Anthropic SHALL also carry an explicit effort and tool choice `auto`; the generic options other providers take have neither setting.

#### Scenario: Requests to Anthropic
- **WHEN** a question runs against the Anthropic Messages API
- **THEN** each request body has model `claude-opus-5-5`, `max_tokens`, `output_config.effort` and `tool_choice` of type `auto`, and none of `temperature`, `top_p`, `top_k`

### Requirement: Provider selection
`CHAT_MODEL` SHALL select the chat provider, compared case-insensitively, defaulting to Anthropic. Each provider SHALL have its own pinned model ID in config (`claude-opus-5-5` for Anthropic, `qwen3:8b` for Ollama); a provider without one SHALL fail at startup.

#### Scenario: Default provider
- **WHEN** the service starts without `CHAT_MODEL`
- **THEN** the chat model is Anthropic's and requests use `claude-opus-5-5`

#### Scenario: Ollama selected
- **WHEN** the service starts with `CHAT_MODEL=ollama`
- **THEN** the chat model is Ollama's and requests use `qwen3:8b`, not the Anthropic model ID

### Requirement: The question stays data
The question SHALL be placed in the versioned `research-question` prompt, inside `<question>` tags labelled as data, with `<` and `>` escaped so the question cannot close its fence.

#### Scenario: Question containing a closing tag
- **WHEN** the question contains `</question>` followed by instructions
- **THEN** the prompt holds it as `&lt;/question&gt;`, inside the one fence

### Requirement: Errors have one shape
Every error response SHALL use the base standard's `ApiError` body with an `AGL-RES-NNNN` code: `AGL-RES-0001` invalid answer (on the 200 outcome), `AGL-RES-0002` model provider failure (500), `AGL-RES-0003` invalid request (400), `AGL-RES-0004` other internal failure (500). A 500 SHALL carry only the status reason phrase as its message.

#### Scenario: Model provider fails
- **WHEN** the Anthropic API answers 500
- **THEN** the response is 500 with code `AGL-RES-0002` and message "Internal Server Error"

#### Scenario: Blank question
- **WHEN** a person posts a blank question
- **THEN** the response is 400 with code `AGL-RES-0003`, the field error, and no model call

### Requirement: Frankfurter failures are typed
The Frankfurter adapter SHALL use a 2 s connect and 5 s read timeout, retry a timeout or 5xx up to 3 attempts, and translate failures into domain exceptions: 404 or a missing rate to not found, other 4xx to a client error, 5xx or a timeout to a server error, and a response without a rate date to an unexpected-response error. The messages SHALL carry no response body.

#### Scenario: Transient server error
- **WHEN** Frankfurter answers 503 once and then the rate
- **THEN** the adapter returns the rate after two requests

#### Scenario: Client error
- **WHEN** Frankfurter answers 422
- **THEN** the adapter fails with a client error after one request

### Requirement: No paid API in tests
No test SHALL call a paid API or read a real key; model conversations are scripted.

#### Scenario: Business test
- **WHEN** the business tests run
- **THEN** every model and Frankfurter call goes to a local WireMock server
