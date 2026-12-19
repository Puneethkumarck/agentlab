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
An agent SHALL read a price per model ID from `agentlab.model.prices`, and the pinned, fallback and, when the agent names one, screening model IDs of the selected provider SHALL each have a price, or startup fails naming the missing model.

#### Scenario: Missing price
- **WHEN** the selected provider's pinned model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`

### Requirement: Cost per run
Every run SHALL keep its token usage by kind (input, output, cache-read, cache-write) summed over all its model calls, and its cost in USD as the sum of each call's usage priced at the model that served that call (AG-O4).

#### Scenario: Two calls with cache
- **WHEN** a run's first call uses 3,000 input and 2,300 cache-write tokens and its second 2,300 cache-read and 500 input tokens, with 100 output tokens each, on Opus 5.5
- **THEN** the run's usage is 3,500 input, 200 output, 2,300 cache-read and 2,300 cache-write tokens, and its cost is the sum of both calls' costs

#### Scenario: Fallback mid-run
- **WHEN** a run's first call is served by the primary model and its second by the fallback model
- **THEN** each call is priced at its own model's price

#### Scenario: Unknown model on a reply
- **WHEN** a reply names no model, or a model with no configured price
- **THEN** the call is priced at the model the request asked for, and the run never fails for lack of a price
