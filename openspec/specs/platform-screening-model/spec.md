# platform-screening-model Specification

## Purpose

A second, smaller model an agent can name for quick decisions, such as whether a message is meant for it, beside the model that answers.

## Requirements

### Requirement: An agent can name a screening model
An agent MAY set `agentlab.model.screening` with an ID per provider, an output limit and an effort, which is `low` unless set. The platform SHALL then provide the screening model's settings and a `ScreeningModelAdvisor`, each bean backing off when the application defines its own, and publish the metrics of the screening model's circuit breaker. An agent that does not set it SHALL get neither, and SHALL behave as before.

#### Scenario: Configured
- **WHEN** an agent names a screening model
- **THEN** it can build a stage on that model with its own output limit and effort

#### Scenario: Not configured
- **WHEN** an agent sets only its IDs, fallback IDs and prices
- **THEN** it starts without a screening advisor or its circuit breaker

### Requirement: A screening call gives a typed result
A call to the screening model SHALL go through `StageCaller`: structured output, code validation and one repair. The request SHALL carry the screening model's ID, output limit and effort, and no sampling parameter; the repair of a cut-off reply gets the higher limit every stage gets.

#### Scenario: Request on the wire
- **WHEN** a stage is called on the screening model
- **THEN** the request names that model, its output limit, its effort and the schema, with no `temperature`, `top_p` or `top_k`, and the stage gets its record

### Requirement: A screening call counts in its run and shows in the trace
Each call to the screening model SHALL be priced at that model's price in its run's cost, and its chat span SHALL carry the model's ID and the stage's name.

#### Scenario: Two models in one run
- **WHEN** a run makes one call to the primary and one to the screening model
- **THEN** its cost is the sum of both calls, each at its own model's price, and each has its own chat span

### Requirement: An outage of the screening model stays its own
A screening call that fails with a transient error SHALL be retried as configured and then fail as `ModelUnavailableException`, naming the run. The screening model SHALL sit behind a circuit breaker of its own, `model-screening`; while it is open, calls SHALL fail without a request. Neither an outage of the screening model nor one of the primary SHALL affect calls to the other.

#### Scenario: Screening model down
- **WHEN** the screening model answers 529 to every request
- **THEN** the call fails after 4 requests to it and none to the fallback model, the run is not switched to the fallback, and the primary's breaker counts no failure

#### Scenario: Primary model down
- **WHEN** a run was switched to the fallback model, or the primary's breaker is open
- **THEN** a screening call still goes to the screening model

#### Scenario: Open breaker
- **WHEN** the screening model's breaker is open
- **THEN** a screening call fails at once without a request
