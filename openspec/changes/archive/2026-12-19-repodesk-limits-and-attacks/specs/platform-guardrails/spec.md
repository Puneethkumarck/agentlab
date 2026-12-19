## MODIFIED Requirements

### Requirement: Agents extend or replace the guards
A `Guard` bean an agent declares SHALL run after the default guards at input and at output, and an `OutputGuard` bean at output only. An agent's own `Guardrails` bean SHALL replace the platform's.

#### Scenario: Agent guard
- **WHEN** an agent declares a `Guard` bean that refuses a text
- **THEN** that text is refused at input and at output, after the default guards passed it

#### Scenario: Guard for answers only
- **WHEN** an agent declares an `OutputGuard` bean that refuses a text
- **THEN** that text passes at input and is refused at output

#### Scenario: Agent's own guardrails
- **WHEN** an agent declares its own `Guardrails` bean
- **THEN** the platform's `Guardrails` is not created and the `GuardAdvisor` uses the agent's
