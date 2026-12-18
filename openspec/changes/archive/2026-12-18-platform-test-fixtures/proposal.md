## Why

#52 froze the existing breaches of "test classes hold only tests" so `make fast` could start enforcing the rule. Most of the frozen entries are in the platform modules. Until they move out, each test builds its own copy of the same chat client, tool callback, run context or meter read, and the freeze stores still carry them. Issue #53 empties the stores of `platform-core`, `platform-test` and `platform-eval`.

## What Changes

- **The stores hold 86 entries, not the issue's 56 methods and 9 types.**
  - `platform-core`: 78 entries. `platform-test`: 5. `platform-eval`: 3.
  - Of the 86, 64 are methods and 22 are nested types.
  - The issue's count left out 11 nested `@Configuration` classes. The `assertViolation` it names is already gone (#63).
- **Helpers move to `{Name}Fixtures` classes in the module's `testFixtures`.**
  - Each fixture class is `public final`, has a private constructor, and holds only `public static` members.
  - Tests use static imports.
  - Fixtures go in the production package of the code they serve, as `RunFixtures` and `ToolCallingFixtures` already do.
- **Copies are merged.** Four kinds of helper are repeated across test classes:
  - the chat client builder (3 copies);
  - tool callbacks (5 variants), merged to one `Map`-input builder with explicit `returnDirect`, plus the `String` echo tool the tool-error tests need;
  - run contexts (4);
  - meter, observation and guard-decision readers and builders (2 each).
- **Fakes become named fixture types in `testFixtures`:**
  - `RoutingModel`, `TransientFailure`, `SlowModel`;
  - `FailingGuard`, `HangingGuard`, `RecordingAuditLog`;
  - the observation-capturing handler;
  - `ReturnDirectFinalAnswerTest`'s `Answer` and `Tools`;
  - `MissingException`.
- **Helpers that read a test's own state take that state as an argument**, as `ToolCallingFixtures.recording(name, applied, …)` already does. Examples are the appender, the log exporter, the meter registry, the clock and the list of tools run.
- **Nested `@Configuration` classes become `@TestConfiguration`.**
  - These are the bean sets one `ApplicationContextRunner` test class registers with `withUserConfiguration`.
  - #52's rule allows `@TestConfiguration` classes in a test class, and it is Spring's annotation for test-only configuration. These classes stay beside the test that reads them.
  - The Testing Standards' wording on bean helpers is #64's, a human decision; this change does not touch it.
- **Shared assertion helpers go to a `TestUtils` in `platform-core`'s `testFixtures`.** These are `onlyJson(appender)` and `onlyRecord(exporter)`, which assert there is one line and read it.
- **No production code, rule or standard changes.**

## Capabilities

### New Capabilities

### Modified Capabilities
- `test-shape-rules`: the platform modules' freeze stores are empty, so a helper added to a platform test class fails the fast gate with no frozen entries to hide among.

## Impact

- Test code only: `platform-core`, `platform-test` and `platform-eval` (`test`, `integrationTest`, `testFixtures`). Their freeze stores shrink to their rule keys.
- `platform-core/build.gradle` gains `testFixturesApi` dependencies for the types its fixtures expose (`platform-test`, the Anthropic starter, logback, OpenTelemetry SDK testing, Micrometer tracing test, spring-web).
- `agents/research` keeps its own frozen entries; #54 moves them.
