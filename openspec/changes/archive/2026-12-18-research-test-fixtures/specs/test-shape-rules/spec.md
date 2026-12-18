## MODIFIED Requirements

### Requirement: Platform modules hold no frozen helpers
The freeze stores of `platform-core`, `platform-test`, `platform-eval` and `agents/research` SHALL hold no violation of "test classes hold only tests": every helper method and nested type of their test classes lives in a fixture in the module's `testFixtures`, in an abstract base class, or is a `@Nested` or `@TestConfiguration` class. A helper that several test classes copied SHALL exist once. Every moved test SHALL keep its assertions.

#### Scenario: Stores empty
- **WHEN** `make fast` runs
- **THEN** it passes and every module's freeze store holds the rule key and no violation

#### Scenario: New helper in a platform test
- **WHEN** a private helper method is added to a test class in any module
- **THEN** the frozen rule fails and names that method

#### Scenario: Copies merged
- **WHEN** several test classes built the same chat client, tool callback, run context, guard decision, meter read, observation read, environment, application start, service call or adapter
- **THEN** each now calls one fixture or base-class method for it

#### Scenario: Loop adapters share their wiring
- **WHEN** the framework-loop and hand-written-loop adapter tests build their adapters, providers, guardrails and meters
- **THEN** both use one abstract base class and copy nothing from each other
