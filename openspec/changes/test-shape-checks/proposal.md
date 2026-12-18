# Proposal

## Why

The Testing Standards' shape rules are enforced only by review, so every run repeats the same mistakes. A review of #45 found five of them, and the audit of 2026-12-18 found more than 200 across 146 test classes (issue #52). A check in `make fast` stops a new violation before review.

## What Changes

- Six test-shape rules, defined once in `platform-test` and run by `make fast` in every module over the `test`, `integrationTest` and `businessTest` source sets (and, for the banned-API and sleep rules, `testFixtures`):
  1. A test class declares only tests, lifecycle methods, `@Bean` and `@DynamicPropertySource` methods and `@MethodSource` providers, and no nested types but `@Nested` and `@TestConfiguration` classes. This is stricter than the Testing Standards, at the owner's direction.
  2. `@SpringBootTest` sits only on abstract base classes.
  3. No generic Mockito matchers, no `Mockito.when` or `verify`, no JUnit assertions and no Hamcrest.
  4. No `Thread.sleep`.
  5. Test methods are named `should…`, and `@Nested` classes `When…` or `…Tests`.
  6. Every test has `// when` and `// then`, or `// when/then`. `assertThatThrownBy` appears only under `// when/then`, and `// when` holds exactly one statement.
- Rule 1's 130 existing violations are frozen in a committed store per module. The store only shrinks; #53 and #54 empty it.
- Every existing violation of rules 2–6 is fixed, with each test's assertions unchanged.
- `make fast` now compiles the `integrationTest` and `businessTest` source sets, because the checks read their classes.

## Capabilities

### New Capabilities
- `test-shape-rules`: the structure every test class must have (what it may declare, the APIs it may use, its names and its given/when/then markers), checked in the fast gate for every module and test source set.

### Modified Capabilities
None.

## Impact

- `platform-test`: new rule classes, a source checker for the markers, a base test each module extends, rule fixtures under `com.agentlab.fixtures.testshape`.
- Root `build.gradle`: the `test` task depends on compiling the other test source sets and passes their class and source directories and the module's freeze store to the test JVM.
- Each module (`platform-core`, `platform-eval`, `platform-test`, `agents/research`): a one-line subclass and a committed freeze store under `src/test/archunit-store`.
- Existing tests: marker, naming, matcher and `@SpringBootTest` fixes, and two fakes that block on a latch instead of sleeping. No production code changes.
- No new dependency: the marker check parses source with the JDK's own compiler API.
