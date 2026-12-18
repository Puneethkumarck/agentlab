# Proposal

## Why

The Testing Standards reserve `// when/then` for exception tests, and `// when` holds exactly one call. The marker check from #52 accepts `// when/then` on any test, so a test with several actions passes by renaming its markers; #52's own first draft did that (issue #63).

## What Changes

- The marker check accepts a `// when/then` section only when it asserts an exception or its absence: a call to `assertThatThrownBy`, `assertThatCode`, `assertThatExceptionOfType`, `assertThatNoException`, `catchThrowable`, `catchThrowableOfType` or AssertJ's `assertThatIllegalArgumentException` family, between the marker and the next marker or the end of the test.
- The 50 existing tests that break it are fixed with their assertions unchanged:
  - The 16 MockMvc tests split `perform` (`// when`) from `andExpect` (`// then`).
  - The 31 `AgentArchitectureRulesTest` tests inline their helpers' `assertThatThrownBy` / `assertThatCode`.
    - This removes `assertViolation` and `assertCompliant`, so platform-test's frozen store shrinks.
  - Two architecture tests wrap `rule.check(classes)` in `assertThatCode(...).doesNotThrowAnyException()`.
  - Two `ModelRepliesTest` tests split into `// when` and `// then`.
- The `check pending: #63` learnings entry is deleted.

## Capabilities

### New Capabilities
None.

### Modified Capabilities
- `test-shape-rules`: the given/when/then requirement limits `// when/then` to exception tests.

## Impact

`TestSourceShape` and its test and fixtures in `platform-test`; the 50 test methods above; `docs/agents/learnings.md`. No production code.
