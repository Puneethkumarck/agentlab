# Proposal

## Why

AG-H1 and ADR-0001 require the hexagonal rules, and the ban on Spring AI and provider SDKs in domain and application code, to live once in `platform-test` and run in the fast gate for every agent. Issue #3 (parent #1) adds them before any production code, so agent 1's first class is already checked.

## What Changes

- `platform-test` gains shared ArchUnit rules taking a module's base package: the hexagonal layers and their allowed dependencies (Architecture Standards §2), the framework-free domain, Spring in the domain only for wiring and transactions, entities, controllers and adapters in their layers, the general coding rules, and tests in the package of their class.
- A rule forbids domain and application code from depending on Spring AI (`org.springframework.ai..`) or a provider SDK (`com.anthropic..`, `com.openai..`), while the domain may use `platform-core`'s Spring-free `run` package and no other part of the platform.
- A rule keeps `platform-core`'s `run` package (`com.agentlab.platform.run`) free of Spring and Spring AI; `platform-core` runs it in its unit tests.
- An abstract JUnit test in `platform-test` runs every agent rule for a given base package; the research module extends it in `src/test/java`, so `make fast` runs it.
- `platform-test`'s own unit tests show each rule failing on a deliberately violating fixture class and passing on a compliant one.

## Capabilities

### New Capabilities
- `architecture-rules`: the shared architecture rules every agent module and the platform's `run` package are held to, and where they run.

### Modified Capabilities

None.

## Impact

- New code in `platform-test/src/main/java` and `src/test/java`; new tests in `platform-core` and `agents/research`.
- `platform-test` test classpath gains Spring AI, the Anthropic and OpenAI starters, `spring-web` and `jakarta.persistence-api`, for the fixtures only.
- Every later agent module adds one `ArchitectureTest` extending the shared one.
