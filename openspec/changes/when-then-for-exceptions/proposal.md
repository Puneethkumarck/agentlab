# Proposal

## Why

The Testing Standards reserve `// when/then` for exception tests, and `// when` holds exactly one call. The marker check from #52 accepts `// when/then` on any test, so a test with several actions passes by renaming its markers; #52's own first draft did that (issue #63).

## What Changes

- The marker check accepts a `// when/then` section only when its first statement asserts an exception or its absence (AssertJ's `assertThatThrownBy`, `assertThatCode`, `assertThat…Exception`, `catch…` and `then…` forms) and every later statement is an assertion or verification.
- The 51 existing tests that break it are fixed with their assertions unchanged:
  - The 15 MockMvc tests split `perform` (`// when`) from `andExpect` (`// then`).
  - The 31 `AgentArchitectureRulesTest` tests inline their helpers' `assertThatThrownBy` / `assertThatCode`.
    - This removes `assertViolation` and `assertCompliant`, so platform-test's frozen store shrinks.
    - They become two parameterized tests (23 violations, 8 compliant rules) with each old test's name kept as its argument-set name, and the two `forEach` folds become one case per agent rule.
  - Two architecture tests wrap `rule.check(classes)` in `assertThatCode(...).doesNotThrowAnyException()`.
  - Two `ModelRepliesTest` tests split into `// when` and `// then`; one of them checked two calls and becomes two tests.
  - `ScriptedChatModelTest` made a second call after its `assertThatThrownBy`; the first call moves to `// given` through `catchThrowable`.
- The `check pending: #63` learnings entry is deleted.

## Capabilities

### New Capabilities
None.

### Modified Capabilities
- `test-shape-rules`: the given/when/then requirement limits `// when/then` to exception tests.

## Impact

`TestSourceShape` and its test and fixtures in `platform-test`; the 50 test methods above; `docs/agents/learnings.md`. No production code.
