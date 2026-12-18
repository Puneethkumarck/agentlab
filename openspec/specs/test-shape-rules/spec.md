# test-shape-rules Specification

## Purpose

Holds every test class in every module to the structure of the Testing Standards: what a test class may declare, which test APIs it may use, how tests are named and marked. Checked in the fast gate, so a violation fails before review.

## Requirements

### Requirement: Checked in the fast gate for every module and test source set
The fast gate SHALL run every test-shape rule in every Java module over the classes and sources of the `test`, `integrationTest` and `businessTest` source sets, and run the `@SpringBootTest`, banned-API and sleep rules over `testFixtures` too. A module without a shape-test entry point SHALL fail the fast gate. A change to a class or source file in any of those source sets SHALL rerun the checks. Deliberate rule fixtures under `com.agentlab.fixtures` are not checked.

#### Scenario: Helper added to an integration test
- **WHEN** a helper method is added to a test class in `integrationTest` and the fast gate runs
- **THEN** the fast gate fails and names the method

#### Scenario: Helper added to a business test
- **WHEN** a helper method is added to a test class in `businessTest` and the fast gate runs
- **THEN** the fast gate fails and names the method

#### Scenario: Module without the shape test
- **WHEN** a module's `src/test/java` holds no subclass of the shape-test entry point
- **THEN** the fast gate fails and names the module

#### Scenario: Rule fixtures
- **WHEN** the fast gate checks `platform-test`, whose rule fixtures break every rule on purpose
- **THEN** the fixtures are not reported

### Requirement: Test classes hold only tests
A test class SHALL declare only tests, lifecycle methods, `@Bean` and `@DynamicPropertySource` methods, `@MethodSource` providers and overrides of inherited methods, and no nested types but `@Nested` and `@TestConfiguration` classes. Each offending method or type SHALL be its own violation.

#### Scenario: What a test class is
- **WHEN** a concrete class declares a test, inherits one, is `@Nested`, or encloses a `@Nested` class
- **THEN** it is a test class; an abstract class is not, and anonymous classes, synthetic and lambda methods are not checked

#### Scenario: Helper beside nested tests
- **WHEN** a class whose tests all sit in `@Nested` classes declares a helper method
- **THEN** the rule fails and names that method

#### Scenario: Override of an inherited hook
- **WHEN** a class that inherits its tests overrides the base class's abstract method and declares a helper
- **THEN** the rule names the helper and not the override

#### Scenario: Private helper method
- **WHEN** a test class declares a private method that builds a test object
- **THEN** the rule fails and names that method

#### Scenario: Nested fake
- **WHEN** a test class declares a nested record or class that is neither `@Nested` nor `@TestConfiguration`
- **THEN** the rule fails and names that type

#### Scenario: Allowed members
- **WHEN** a test class declares tests, a `@BeforeEach` method, a static provider named by `@MethodSource` (also from one of its `@Nested` classes), a `@DynamicPropertySource` method, a `@Nested` class and a `@TestConfiguration` class with a `@Bean` method, and its tests use lambdas
- **THEN** the rule passes

#### Scenario: Helpers in an abstract base class
- **WHEN** an abstract base class declares helper methods
- **THEN** the rule passes

### Requirement: Existing helper violations frozen
Rule "test classes hold only tests" SHALL run frozen against a committed violation store per module that holds the violations present when the rule was introduced. A violation not in the store SHALL fail; a violation removed from the code SHALL be removed from the store, which never grows. A store that does not hold the rule under its current description SHALL fail rather than freeze anew, and so SHALL a run that imports none of the module's test classes.

#### Scenario: New helper in a class with frozen helpers
- **WHEN** a class whose helper methods are in the store gains another helper method
- **THEN** the frozen rule fails and names only the new method

#### Scenario: Rule description changed
- **WHEN** the rule's description no longer matches the key in the module's store
- **THEN** the check fails and names the store

#### Scenario: Frozen helper removed
- **WHEN** a helper method recorded in the store is moved out of its test class
- **THEN** the frozen rule passes and the store no longer holds it

### Requirement: Spring Boot tests through base classes
`@SpringBootTest` SHALL appear only on abstract classes.

#### Scenario: Concrete Spring Boot test
- **WHEN** a concrete test class is annotated `@SpringBootTest`
- **THEN** the rule fails and names the class

#### Scenario: Abstract base class
- **WHEN** an abstract base class is annotated `@SpringBootTest` and a test class extends it
- **THEN** the rule passes

### Requirement: Banned test APIs
Tests and test fixtures SHALL NOT call Mockito's generic argument matchers (every `ArgumentMatchers` method except the `argThat` family and `assertArg`), Mockito's `when` or `verify…` methods, `InOrder.verify…`, or JUnit's `Assertions` or `Assert`, and SHALL NOT depend on Hamcrest, whether a call goes through `Mockito`, `BDDMockito` or `ArgumentMatchers`.

#### Scenario: Generic matcher through BDDMockito
- **WHEN** a test stubs with `given(port.find(any())).willReturn(...)`
- **THEN** the rule fails and names `any`

#### Scenario: eq matcher
- **WHEN** a test calls `eq(value)`
- **THEN** the rule fails

#### Scenario: Mockito when and verify
- **WHEN** a test calls `Mockito.when(...)` or `Mockito.verify(...)`
- **THEN** the rule fails

#### Scenario: JUnit or Hamcrest assertion
- **WHEN** a test calls `Assertions.assertEquals` from JUnit, or Hamcrest's `assertThat`
- **THEN** the rule fails

#### Scenario: argThat and BDD verification
- **WHEN** a test uses `argThat(...)`, `given(...)` and `then(mock).should()`
- **THEN** the rule passes

### Requirement: No sleeping in tests
Tests and test fixtures SHALL NOT call `Thread.sleep` or `TimeUnit.sleep`.

#### Scenario: Slow fake sleeps
- **WHEN** a fake in a test class or in `testFixtures` calls `Thread.sleep`
- **THEN** the rule fails and names the caller

### Requirement: Test names
Every test method SHALL be named `should` followed by an upper-case letter and letters or digits, and every `@Nested` class SHALL be named `When…` or `…Tests`.

#### Scenario: Test not named should
- **WHEN** a test method is named `testSearch`
- **THEN** the rule fails and names it

#### Scenario: Nested class named otherwise
- **WHEN** a `@Nested` class is named `Search`
- **THEN** the rule fails

#### Scenario: Compliant names
- **WHEN** a test is named `shouldReturnPageWhenTitleExists` inside `@Nested` class `WhenPageExists` or `CachingTests`
- **THEN** the rule passes

### Requirement: Given / when / then markers
Every test method in a test source set SHALL hold `// when` followed later by `// then`, or `// when/then`. A `// when/then` section (the statements of its block from the marker to the next marker or the block's end) SHALL start with an exception assertion (AssertJ's `assertThatThrownBy`, `assertThatCode`, `assertThatExceptionOfType`, `assertThatNoException`, `assertThat…Exception`, `catchThrowable…`, `catch…Exception`, or their `then…` forms), and every later statement in it SHALL be an assertion or verification. `assertThatThrownBy` SHALL be called only where the nearest marker above it is `// when/then` (`// when / then` is the same marker). The statements of the block holding a `// when` marker, from the marker to the next `// then` or the end of that block, SHALL be exactly one. Each violation SHALL name the file, line and test.

#### Scenario: Test without markers
- **WHEN** a test has no `// when` and no `// when/then`
- **THEN** the marker check fails and names the test

#### Scenario: Two statements under when
- **WHEN** a test has two statements between `// when` and `// then`
- **THEN** the marker check fails

#### Scenario: Exception asserted under then
- **WHEN** a test calls `assertThatThrownBy` after `// then`
- **THEN** the marker check fails

#### Scenario: when/then without an exception assertion
- **WHEN** a test's `// when/then` section performs an action and asserts on its result with `assertThat`, or calls a helper that asserts
- **THEN** the marker check fails, names the test and says to use `// when` and `// then`

#### Scenario: Action after the exception assertion
- **WHEN** a `// when/then` section calls the code under test again after its `assertThatThrownBy`
- **THEN** the marker check fails

#### Scenario: Folded checks
- **WHEN** a `// when/then` section runs `rules.forEach(rule -> assertThatCode(...))`
- **THEN** the marker check fails

#### Scenario: Compliant tests
- **WHEN** a test has `// given`, `// when` with one statement and `// then`, another has `// when/then` with `assertThatThrownBy`, a third has `// when/then` with `assertThatCode(...).doesNotThrowAnyException()`, and others use `assertThatIllegalArgumentException()` followed by `then(model).shouldHaveNoInteractions()`, `catchThrowable` and `thenThrownBy`
- **THEN** the marker check passes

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
