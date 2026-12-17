# Spec Delta

## ADDED Requirements

### Requirement: Stubs keyed on the requested model
The Anthropic stubs SHALL script a conversation or a lasting failure for one model ID, matched on the request's `model`, so a primary and a fallback model can answer differently in one test, and SHALL build a refusal reply and a reply that starts with a thinking block.

#### Scenario: Primary fails, fallback scripted
- **WHEN** the primary model is stubbed to fail with 500 and the fallback model to answer two replies
- **THEN** every request for the primary gets 500 and successive requests for the fallback get the two replies in order

#### Scenario: Refusal reply
- **WHEN** a test builds a refusal reply
- **THEN** its body has empty content, `stop_reason` `refusal` and a `stop_details` of type `refusal`
