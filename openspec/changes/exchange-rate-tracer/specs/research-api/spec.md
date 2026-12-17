# Spec Delta

## Purpose

Lets a person ask the research assistant one question over HTTP and get a typed run outcome, the run ID and, when answered, a research report whose facts cite sources fetched by code during that run.

## ADDED Requirements

### Requirement: Ask a question
`POST /v1/questions` with a question SHALL run the research engine once and return 200 with the run outcome, the run ID, no error code when answered, and the research report when answered.

#### Scenario: Exchange-rate question answered
- **WHEN** a person posts "What is 100 NOK in EUR today?" and the model calls `exchange_rate` then `final_answer` citing source 0
- **THEN** the response is 200 with outcome `ANSWERED`, a run ID, no error code, and a report whose answer cites source 0

### Requirement: Sources are built by code
Each source SHALL be created by code from a tool result during the run, never from model output. An exchange-rate source SHALL carry the currency pair, the rate, the rate date and the fetch time.

#### Scenario: Frankfurter source
- **WHEN** the `exchange_rate` tool fetches the NOK/EUR rate from Frankfurter
- **THEN** the report's source 0 holds pair NOK/EUR, Frankfurter's rate and rate date, and the time the tool fetched it

### Requirement: Conversion runs in code
The `exchange_rate` tool SHALL compute any amount conversion in domain code and return the converted amount to the model.

#### Scenario: Amount converted
- **WHEN** the tool is asked for 100 NOK in EUR at rate 0.0851
- **THEN** it returns 8.51 EUR, rounded to the quote currency's minor unit

#### Scenario: Unknown currency code
- **WHEN** the tool is asked for a currency that is not an ISO 4217 code
- **THEN** the lookup fails with an unknown-currency error and no rate is fetched

### Requirement: Final answer tool
The final answer SHALL arrive through a `final_answer` tool whose schema is generated from a record carrying only the answer text and citation indexes. Tool choice SHALL be `auto`, never forced.

#### Scenario: Run ends on final answer
- **WHEN** the model calls `final_answer`
- **THEN** the loop ends without another model call, and the engine builds the report from the captured final answer and the run's sources

#### Scenario: Model ends without final answer
- **WHEN** the model replies with text and no `final_answer` call
- **THEN** the outcome is `INVALID_ANSWER` with its error code and no report

### Requirement: Report validation
An answered report SHALL have at least one citation, and every citation SHALL point to a source fetched in the same run; otherwise the outcome is `INVALID_ANSWER`.

#### Scenario: Citation to an unfetched source
- **WHEN** the final answer cites source 3 and the run fetched one source
- **THEN** validation fails and the outcome is `INVALID_ANSWER`

### Requirement: Model request shape
Every model request SHALL carry the pinned model ID, `max_tokens`, an explicit effort and tool choice `auto`, and SHALL NOT carry `temperature`, `top_p` or `top_k`.

#### Scenario: Requests to Anthropic
- **WHEN** a question runs against the Anthropic Messages API
- **THEN** each request body has model `claude-opus-5-5`, `max_tokens`, `output_config.effort` and `tool_choice` of type `auto`, and none of `temperature`, `top_p`, `top_k`

### Requirement: Provider selection
`CHAT_MODEL` SHALL select the chat provider, defaulting to Anthropic with model `claude-opus-5-5`.

#### Scenario: Default provider
- **WHEN** the service starts without `CHAT_MODEL`
- **THEN** the chat model is Anthropic's

#### Scenario: Ollama selected
- **WHEN** the service starts with `CHAT_MODEL=ollama`
- **THEN** the chat model is Ollama's

### Requirement: No paid API in tests
No test SHALL call a paid API or read a real key; model conversations are scripted.

#### Scenario: Business test
- **WHEN** the business tests run
- **THEN** every model and Frankfurter call goes to a local WireMock server
