# Spec Delta

## MODIFIED Requirements

### Requirement: Errors have one shape
Every error response SHALL use the base standard's `ApiError` body with an `AGL-RES-NNNN` code: `AGL-RES-0001` invalid answer (on the 200 outcome), `AGL-RES-0002` model unavailable past the fallback (503), `AGL-RES-0003` invalid request (400), `AGL-RES-0004` other internal failure (500), `AGL-RES-0005` not found (on the 200 outcome). A 500 SHALL carry only the status reason phrase as its message.

#### Scenario: Model provider fails
- **WHEN** the Anthropic API answers 500 to every request for both models
- **THEN** the response is 503 with code `AGL-RES-0002`

#### Scenario: Model provider rejects the request
- **WHEN** the Anthropic API answers 400
- **THEN** the response is 500 with code `AGL-RES-0004` and message "Internal Server Error"

#### Scenario: Blank question
- **WHEN** a person posts a blank question
- **THEN** the response is 400 with code `AGL-RES-0003`, the field error, and no model call

## ADDED Requirements

### Requirement: Fallback model per provider
Each provider SHALL have a pinned fallback model ID in config (`research.model.fallback-ids`: `claude-sonnet-5-5` for Anthropic, `qwen3:4b` for Ollama); a selected provider without one SHALL fail at startup. Fallback requests SHALL follow the same request shape as primary ones, with the fallback model ID.

#### Scenario: Fallback request to Anthropic
- **WHEN** a question falls back under the default provider
- **THEN** the fallback request has model `claude-sonnet-5-5`, `max_tokens`, `output_config.effort`, `tool_choice` `auto` and the same tools

#### Scenario: No fallback ID
- **WHEN** the service starts with a provider that has no fallback model ID
- **THEN** startup fails naming `research.model.fallback-ids`

### Requirement: Answer through a model outage
When the primary model is down and the fallback model answers, the question SHALL be answered as usual, under both loops.

#### Scenario: Primary 5xx, fallback answers
- **WHEN** the primary model answers 500 from the second step on and the fallback model finishes the run with a valid final answer
- **THEN** the response is 200 with outcome `ANSWERED` and the report, and the fallback requests carry no thinking block

### Requirement: Model refused outcome
A model reply with `stop_reason: refusal` SHALL end the run with outcome `MODEL_REFUSED`: response 200 with code `AGL-RES-0011`, the run ID and no report. The run SHALL NOT repair it or send it to the fallback model. A guard trip still wins over it, and a final answer recorded earlier in the run still stands.

#### Scenario: Refusal on the first reply
- **WHEN** the model's first reply has `stop_reason: refusal`
- **THEN** the response is 200 with outcome `MODEL_REFUSED`, code `AGL-RES-0011`, the run ID and no report, after exactly one model request

### Requirement: Model outage returns 503
When both models stay unavailable, the response SHALL be 503 with the `ApiError` body: code `AGL-RES-0002`, status "Service Unavailable", a message saying the model is unavailable, its documentation link, and the run ID as `details.errors.runId`.

#### Scenario: Both models down
- **WHEN** the primary and the fallback model both answer 503 to every request
- **THEN** the response is 503 with code `AGL-RES-0002` and a run ID in `details.errors.runId`
