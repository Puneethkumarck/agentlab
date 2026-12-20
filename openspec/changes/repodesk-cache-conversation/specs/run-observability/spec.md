## ADDED Requirements

### Requirement: What a run would cost without a cache
Each finished run SHALL record what its model calls would have cost with every input token at the price of fresh input, as the metric `agentlab.run.cost.uncached` in US dollars, next to its real cost.

#### Scenario: Run with cached tokens
- **WHEN** a run ends that read tokens from the cache and wrote some
- **THEN** the metric counts all of them at the input price, and the output at its own

#### Scenario: Run without a cache
- **WHEN** no call of a run reports cached tokens
- **THEN** both metrics are equal
