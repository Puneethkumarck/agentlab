## MODIFIED Requirements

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
