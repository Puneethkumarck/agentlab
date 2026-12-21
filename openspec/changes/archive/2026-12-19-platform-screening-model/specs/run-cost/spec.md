## MODIFIED Requirements

### Requirement: Configured price per model
An agent SHALL read a price per model ID from `agentlab.model.prices`, and the pinned, fallback and, when the agent names one, screening model IDs of the selected provider SHALL each have a price, or startup fails naming the missing model.

#### Scenario: Missing price
- **WHEN** the selected provider's pinned model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`
