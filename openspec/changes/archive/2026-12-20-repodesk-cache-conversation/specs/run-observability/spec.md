## ADDED Requirements

### Requirement: What the cache saves and costs
Each finished run SHALL record two metrics in US dollars, from the prices of the models it called: `agentlab.run.cache.saved`, what its tokens read from the cache cost less than fresh input, and `agentlab.run.cache.extra`, what its tokens written to the cache cost more than fresh input.

#### Scenario: Run with cached tokens
- **WHEN** a run ends that read tokens from the cache and wrote some
- **THEN** both metrics count that run, each with its own tokens

#### Scenario: Run without a cache
- **WHEN** no call of a run reports cached tokens
- **THEN** both metrics count that run with 0
