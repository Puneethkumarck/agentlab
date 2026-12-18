## ADDED Requirements

### Requirement: Platform modules hold no frozen helpers
The freeze stores of `platform-core`, `platform-test` and `platform-eval` SHALL hold no violation of "test classes hold only tests": every helper method and nested type of their test classes lives in a fixture in the module's `testFixtures`, or is a `@Nested` or `@TestConfiguration` class. A helper that several test classes copied SHALL exist once, as one fixture. Every moved test SHALL keep its assertions.

#### Scenario: Stores empty
- **WHEN** `make fast` runs on the platform modules
- **THEN** it passes and their freeze stores hold the rule key and no violation

#### Scenario: New helper in a platform test
- **WHEN** a private helper method is added to a test class in `platform-core`, `platform-test` or `platform-eval`
- **THEN** the frozen rule fails and names that method

#### Scenario: Copies merged
- **WHEN** several platform test classes built the same chat client, tool callback, run context, guard decision, meter read, observation read, environment or application start
- **THEN** each now calls one fixture for it
