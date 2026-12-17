# Spec Delta

## ADDED Requirements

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
