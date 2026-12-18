## MODIFIED Requirements

### Requirement: Given / when / then markers
Every test method in a test source set SHALL hold `// when` followed later by `// then`, or `// when/then`. A `// when/then` section (from the marker to the next marker or the end of the test) SHALL assert an exception or its absence: it SHALL call `assertThatThrownBy`, `assertThatCode`, `assertThatExceptionOfType`, `assertThatNoException`, `catchThrowable`, `catchThrowableOfType` or an `assertThatIllegal…Exception` / `assertThatNullPointerException` / `assertThatIOException` method. `assertThatThrownBy` SHALL be called only where the nearest marker above it is `// when/then` (`// when / then` is the same marker). The statements of the block holding a `// when` marker, from the marker to the next `// then` or the end of that block, SHALL be exactly one. Each violation SHALL name the file, line and test.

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

#### Scenario: Compliant tests
- **WHEN** a test has `// given`, `// when` with one statement and `// then`, another has `// when/then` with `assertThatThrownBy`, and a third has `// when/then` with `assertThatCode(...).doesNotThrowAnyException()`
- **THEN** the marker check passes
