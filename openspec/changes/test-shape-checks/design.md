# Design

## Context

`make fast` runs each module's `test` task only; `integrationTest` and `businessTest` are compiled first by `make check`. Architecture rules live in `platform-test` (`AgentArchitectureRules`, `AgentArchitectureTest`), and only research extends the base test. `noComments` is a Groovy task over source lines. ArchUnit is 1.5.1. Every Java module (`platform-core`, `platform-eval`, `platform-test`, `agents/research`) has `platform-test` on its test classpath.

## Goals / Non-Goals

**Goals:** one definition of the six rules, one line per module to run them, every test source set covered, rule 1's backlog frozen per module.

**Non-Goals:** moving rule 1's frozen helpers (#53, #54); changing the Testing Standards text (it says bean helpers may stay in the test class; the issue is stricter at the owner's direction, and a standard edit goes to a `ready-for-human` issue); checking the `eval` source set, which holds a program, not tests; checking `@Test` methods in `src/main` (`AgentArchitectureTest`).

## Decisions

1. **ArchUnit rules 1–5 in `TestShapeRules`; one abstract `TestShapeTest` in `platform-test` main runs them; each module adds an empty subclass.** It needs no override: the class and source directories come from the build. Alternative: a Gradle-only task, but that is untestable and cannot reuse ArchUnit. The empty subclass declares no test, so it is not a test class under rule 1 (research's `ArchitectureTest`, which overrides `basePackage()`, is exempt the same way).
2. **The build hands the directories to the test JVM.** The root `build.gradle` makes each module's `test` task depend on compiling `integrationTest`, `businessTest` and `testFixtures`, declares their class directories, the three test source sets' Java sources and the freeze store as task inputs, and passes them as system properties (`agentlab.testShape.testClasses`, `agentlab.testShape.fixtureClasses`, `agentlab.testShape.testSources`, `archunit.freeze.store.default.path`). The `test` runtime classpath does not hold `integrationTest` or `businessTest` classes, so the importer reads the directories by path, through an import option `TestShapeTest.TEST_SOURCE_SETS` that accepts `build/classes/java/{test,integrationTest,businessTest}` and rejects `com/agentlab/fixtures/`. Its sibling `TEST_FIXTURES` accepts `testFixtures` and the `-test-fixtures` jar.
3. **What a test class is:** concrete, and declares a method annotated with a JUnit test annotation, or is annotated `@Nested`. Abstract bases are where the issue sends bean helpers, so they are exempt. Rule 1 is two rules composed: one over methods (each method a violation) and one over member and local classes (each type a violation), so a class already in the store cannot gain helpers unseen.
4. **Rule 3 matches by owner and name, not by import.** A call whose owner is assignable to `ArgumentMatchers` (so `Mockito` and `BDDMockito` too) is banned unless its name ends in `That` (`argThat`, `intThat`…); one whose owner is assignable to `Mockito` and named `when` or `verify…` is banned; any call to `org.junit.jupiter.api.Assertions` and any dependency on `org.hamcrest..` is banned.
5. **Rule 6 parses with the JDK's compiler tree API** (`JavacTask.parse()`), not JavaParser: no new dependency, and it reads every Java 25 construct the compiler does. Markers are found by line (a trimmed line equal to `// when`, `// then`, `// when/then` or `// when / then`), as `noComments` reads comments; statements by position from the parse tree. For `// when`, the innermost block that contains the marker is found and its statements starting after the marker and before the next `// then` (or the block's end) are counted. Fixtures for rule 6 are source text under `platform-test/src/test/resources/testshape/`, so their markers cannot confuse the check of the real test sources.
6. **Freeze store per module at `src/test/archunit-store`.** Store creation stays off (ArchUnit's default), so a missing store fails rather than silently freezing everything; the stores are created once in this change. Store update stays on, so a fixed violation leaves the store. The freeze behaviour is proven by a unit test on a temporary store, never by freezing the fixtures into a committed one.
7. **Fixes of rules 2–6 keep behaviour.** The three client adapter integration tests move `@SpringBootTest`, with identical attributes, to an abstract base class. The two sleeping fakes block on a `CountDownLatch` that is never counted down (the test interrupts or times out as before). `AgentArchitectureRulesTest`'s helper calls get a `// when/then` marker; the helpers themselves are rule 1 backlog.

## Risks / Trade-offs

- [The test JVM writes to `src/test/archunit-store` when a frozen violation is fixed] → that is the intended shrink; the next commit carries it. The store is an input of `test`, so the task reruns.
- [Marker detection by line could see `// when` inside a text block] → no test source has one; rule fixtures sit in resources for this reason.
- [A new module has no store and fails with ArchUnit's "store creation disabled" message] → recorded as a learning: create an empty store with `-Darchunit.freeze.store.default.allowStoreCreation=true` forwarded once.
- [`make fast` now compiles two more source sets] → seconds per module, and compile errors surface earlier.
