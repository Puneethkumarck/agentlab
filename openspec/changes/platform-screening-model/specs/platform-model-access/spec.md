## MODIFIED Requirements

### Requirement: Fail fast on missing model settings
Startup SHALL fail, whichever model beans the application replaces, when the selected provider has no pinned model ID, no fallback model ID, or no price for either, or when the agent names a screening model without an ID for that provider, a price, or an output limit above 0, with a message naming the `agentlab.model` property to set and, for an ID or a price, the model or provider. Retries SHALL be limited to 0 to 3.

#### Scenario: Missing price
- **WHEN** the selected provider's fallback model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`

#### Scenario: Missing pinned ID
- **WHEN** the selected provider has no entry in `agentlab.model.ids`
- **THEN** startup fails naming the provider and `agentlab.model.ids.<provider>`

#### Scenario: Missing screening price
- **WHEN** the agent's screening model has no entry in `agentlab.model.prices`
- **THEN** startup fails naming that model ID and `agentlab.model.prices`

#### Scenario: Screening model for another provider only
- **WHEN** the agent names a screening model, but not for the selected provider
- **THEN** startup fails naming the provider and `agentlab.model.screening.ids.<provider>`

#### Scenario: Screening model without an output limit
- **WHEN** the agent names a screening model without `max-tokens`
- **THEN** startup fails naming `agentlab.model.screening.max-tokens`
