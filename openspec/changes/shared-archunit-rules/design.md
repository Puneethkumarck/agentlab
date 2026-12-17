# Design

## Context

`platform-test` is a library already exposing ArchUnit 1.5.1 as `api`. No module has Java sources yet. The Architecture Standards (§2) give an `ArchitectureTest` template that each service copies into `src/integration-test`. ADR-0001 departs from that: the rules live once in `platform-test` and run in the fast gate. AG-H1 adds the Spring AI and provider-SDK ban and the `run` package exception.

## Goals / Non-Goals

**Goals:**
- One place for the rules; one line per agent module to adopt them.
- Every rule proven to bite by a test, not only by passing on empty modules.

**Non-Goals:**
- The `run` package itself (issue #8 builds it).
- PIT mutation testing (AG-X7, not yet in the build).

## Decisions

- **Rules as static factories, `AgentArchitectureRules`, in `com.agentlab.platform.test.architecture`.** Each takes the base package and returns an `ArchRule`, so a test or a module can check any subset. Alternative: an ArchUnit `@ArchTest` class. Rejected: `@ArchTest` fields need a fixed `@AnalyzeClasses` package, which a shared class cannot know.
- **Abstract `AgentArchitectureTest`** with `basePackage()`; JUnit runs its inherited `@Test` methods in each subclass. It imports production classes only (`DO_NOT_INCLUDE_TESTS`).
- **Unit tests, not integration tests.** ADR-0001 puts the architecture rules in `make fast`; the standard's `src/integration-test` location is the departure.
- **Template ported as written**, including the optional CONTRACTS layer (`<base>.api.model`), which ADR-0001's no-`-api`-module rule leaves possible inside a module. Each rule uses `allowEmptyShould(true)` and the layers are optional, so a module with no code passes.
- **Annotations named by string** (`jakarta.persistence.Entity`, `org.springframework.web.bind.annotation.RestController`): `platform-test` has neither on its classpath.
- **Application means all of `<base>.application..`**, `application.config` included, as AG-H1 reads. Spring AI wiring (`ChatClient` beans) therefore lives in infrastructure config.
- **Domain may use only `com.agentlab.platform.run`** of the platform: the rest of `platform-core` is Spring AI advisors, which belong to infrastructure.
- **The run-package rule is checked in `platform-core`.** Agents only see the compiled jar, and the rule only means something against `platform-core`'s own classes.
- **Provider SDK packages from the resolved jars:** `com.anthropic` (anthropic-java-core) and `com.openai` (openai-java-core). Ollama ships only inside Spring AI, which the rule already bans.
- **Negative tests** use fixture classes under `platform-test/src/test/java/.../architecture/fixtures/<case>/`, imported by package, one violating and one compliant set per rule. `platform-test`'s test classpath adds `spring-ai-client-chat` and the Anthropic starter so the fixtures compile.

## Risks / Trade-offs

- [ArchUnit 1.5.1 reading Java 25 class files] → the first test written is a single-rule check against a fixture; a failure there stops the change early.
- [A rule passing vacuously] → every rule has a negative test, so a typo in a package pattern fails the build.
