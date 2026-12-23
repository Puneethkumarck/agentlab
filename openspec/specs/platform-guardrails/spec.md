# platform-guardrails Specification

## Purpose

The guards every agent gets from `platform-core`, and how an agent adds its own, for both directions or for answers only, or replaces them.

## Requirements

### Requirement: Default guardrails
`platform-core` SHALL provide, for any agent, the injection-marker and PII guards, `Guardrails` and a `GuardAdvisor`. Input SHALL be checked by the injection-marker guard, then the PII guard; output by the PII guard, then the injection-marker guard. The guard timeout SHALL be `agentlab.guard.timeout`, default 1 s, and startup SHALL fail when it is zero or negative.

#### Scenario: Default order
- **WHEN** an agent declares no guard beans of its own
- **THEN** input runs injection then PII, and output runs PII then injection, with a 1 s timeout

#### Scenario: Timeout not positive
- **WHEN** an agent sets `agentlab.guard.timeout` to 0
- **THEN** startup fails naming `agentlab.guard.timeout`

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

### Requirement: Time of the personal-data rules
The rules that find and mask personal data SHALL take time in proportion to the length of the text, and SHALL NOT fail on any text because of its length. The email rule SHALL read at most 127 labels of a domain, the most DNS allows.

#### Scenario: Long text without spaces
- **WHEN** a text of 60,000 characters without spaces and without personal data is checked and masked
- **THEN** both end within a second, and the text is unchanged

#### Scenario: Addresses that touch
- **WHEN** a text holds `a@b.com_c@d.org`
- **THEN** both addresses are masked

#### Scenario: Longest domain
- **WHEN** a text holds an address whose domain has 127 labels
- **THEN** the whole address is masked

#### Scenario: Domain longer than DNS allows
- **WHEN** a domain has more than 127 labels
- **THEN** the labels after the 127th are not read, so they stay unmasked, and the address is found only when a top-level domain stands among the first 127
