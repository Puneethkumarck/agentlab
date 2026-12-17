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
- **Abstract `AgentArchitectureTest`** with `basePackage()`; JUnit runs its inherited `@Test` methods in each subclass. It imports production classes only, through `PRODUCTION_CLASSES`: ArchUnit's `DO_NOT_INCLUDE_TESTS` misses Gradle's `testFixtures` and `integrationTest` output, which every module has, so those are left out too. The test-package rule imports the tests as well. `AgentArchitectureRules.agentRules(base)` lists every agent rule for callers that check them together.
- **Unit tests, not integration tests.** ADR-0001 puts the architecture rules in `make fast`; the standard's `src/integration-test` location is the departure.
- **Template ported, with two tightenings.** The template's APPLICATION layer lists four subpackages, so a class elsewhere in `application` escaped every layer check; here APPLICATION is all of `<base>.application..` but `application.config`. The template also leaves CONFIG unconstrained; here it may not reach infrastructure, as §2's "never call each other" says. The optional CONTRACTS layer (`<base>.api.model`) stays. Each rule uses `allowEmptyShould(true)` and the layers are optional, so a module with no code passes.
- **Domain Spring exceptions from the layer table.** The template's rule allows all of `org.springframework.transaction..`; the Architecture Standards' layer table allows only `org.springframework.transaction.annotation` (with `org.springframework.stereotype`). The rule follows the table, so a `PlatformTransactionManager` in the domain fails, and a compliant fixture shows `@Service`, `@Component`, `@Transactional` and `jakarta.validation` pass.
- **General coding rules filtered by the base package**, like every other rule, rather than the library constants that check every imported class.
- **Test-package rule (Testing Standards) in the shared test**, in the fast gate rather than the standard's `src/integration-test`, per ADR-0001.
- **Annotations named by string** (`jakarta.persistence.Entity`, `org.springframework.web.bind.annotation.RestController`): `platform-test` has neither on its classpath.
- **Application means all of `<base>.application..`**, `application.config` included, as AG-H1 reads. Spring AI wiring (`ChatClient` beans) therefore lives in infrastructure config.
- **Domain may use only `com.agentlab.platform.run`** of the platform: the rest of `platform-core` is Spring AI advisors, which belong to infrastructure.
- **The run-package rule is checked in `platform-core`.** Agents only see the compiled jar, and the rule only means something against `platform-core`'s own classes.
- **Provider SDK packages from the resolved jars:** `com.anthropic` (anthropic-java-core) and `com.openai` (openai-java-core). Ollama ships only inside Spring AI, which the rule already bans.
- **Negative tests** use fixture classes in `platform-test`'s test sources, each case a fake module under `com.agentlab.fixtures.architecture.<case>` (outside `com.agentlab.platform`, so the platform rule does not see them as platform code), plus fake run-package and advisor classes under `com.agentlab.platform.run.testfixture` and `com.agentlab.platform.advisor.testfixture`. One compliant module passes every rule. `platform-test`'s test classpath adds Spring AI, the Anthropic and OpenAI starters, `spring-web` and `jakarta.persistence-api` so the fixtures compile.

## Risks / Trade-offs

- [ArchUnit 1.5.1 reading Java 25 class files] → the first test written is a single-rule check against a fixture; a failure there stops the change early.
- [A rule passing vacuously] → every rule has a negative test, so a typo in a package pattern fails the build.
