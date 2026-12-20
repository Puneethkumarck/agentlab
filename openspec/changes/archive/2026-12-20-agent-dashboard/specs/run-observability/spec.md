## ADDED Requirements

### Requirement: Percentiles over any time
The platform SHALL export histogram buckets for runs, screenings, model calls and tool calls, so that percentiles can be computed over any time and over several agents. It SHALL NOT export buckets for steps, tokens and cost.

#### Scenario: Buckets
- **WHEN** a run and its steps are recorded in an agent that sets nothing
- **THEN** the run timer has buckets and the steps summary has none

### Requirement: Objectives are metrics
The platform SHALL report each agent's objectives as gauges from its start: the share of runs that end answered or not found (default 0.95) and the p95 time of a run (default 60 seconds). An agent SHALL be able to set its own.

#### Scenario: Defaults
- **WHEN** an agent starts without objectives of its own
- **THEN** the gauges show 0.95 and 60 seconds

### Requirement: Health checks are not observed
The platform SHALL create no trace and no request metric for a request to the health endpoint, unless the agent sets `agentlab.telemetry.health-checks` to true. Requests to other endpoints SHALL be observed.

#### Scenario: Health check
- **WHEN** the health endpoint or one of its groups is asked
- **THEN** no observation is made

#### Scenario: Another request
- **WHEN** another endpoint is asked, also one whose path only starts with the same letters
- **THEN** it is observed

### Requirement: A made-up tool name is not a label
When the model calls a tool that does not exist, the platform SHALL record the call under the tool name `unknown` in every metric.

#### Scenario: Unknown tool
- **WHEN** the model calls `teleport`, which does not exist
- **THEN** the tool-call counter and the tool timer show an error or a call for `unknown`, and no metric has the label `teleport`
