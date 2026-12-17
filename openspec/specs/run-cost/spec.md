# run-cost Specification

## Purpose

The price of a run's tokens: Spring-free token usage and per-model prices in the run package, and the price each research model must have configured.

## Requirements

### Requirement: Cost of token usage
The run package SHALL compute a cost in USD from token usage (input, output, cache-read and cache-write tokens) and a model price per million tokens of each kind, without any Spring or Spring AI type.

#### Scenario: Opus 5.5 call
- **WHEN** a call used 10,000 input, 2,000 output and 40,000 cache-read tokens on a price of $4 input, $20 output and $0.20 cache read per million
- **THEN** its cost is $0.088

### Requirement: Configured price per model
Research SHALL read a price per model ID from `research.model.prices`, and the pinned and fallback model IDs of the selected provider SHALL each have a price, or startup fails naming the missing model.

#### Scenario: Missing price
- **WHEN** the selected provider's pinned model has no entry in `research.model.prices`
- **THEN** startup fails naming that model ID and `research.model.prices`
