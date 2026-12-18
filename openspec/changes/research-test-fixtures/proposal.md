## Why

#53 emptied the platform modules' freeze stores. `agents/research` still holds 67 frozen helper methods and 2 nested types. Ten business tests carry the same `ask` helper, and the two loop-adapter tests carry the same adapter wiring. Issue #54 empties research's store.

## What Changes

- **Business-test helpers that call the service or read the stubs move to `BusinessTest`:**
  - `ask(question)` (ten copies), and for integration tests `ask()` in `ResearchIntegrationTest`;
  - `exchange(question)` (the two `Reply` exchanges);
  - `toolResultText(request)` and `toolResult(request, type)`, which read what the model was sent back after a tool call (four copies).
- **The two loop-adapter tests share an abstract `LoopAdapterTest`.**
  - It holds their common fields (meters, telemetry, provider mocks, audit, guardrails), the adapter builders and `runs(outcome)`.
  - Nothing is copied between them.
- **Pure factories and stub bodies go to `{Name}Fixtures` in research's `testFixtures`:**
  - `Reply`;
  - the wiki-search tool call;
  - the guard-tripped response;
  - repair results and stopped runs;
  - request reading, span reading, and chat-endpoint stubs and counts;
  - seed-dataset families;
  - property binders.
- **Shared assertion helpers go to research's `TestUtils`:** the prompt-caching checks and `only(spans, name)`.
- **Helpers that already exist in `platform-core`'s fixtures are reused, not copied.** `toolCalls`, `onlyJson`, `toolError` and `echoTool`-style builders come from there, and research's `testFixtures` gains `testFixtures(project(':platform-core'))`.
- **The store file stays, empty, as in #53.**
  - The issue asks for it to be deleted so the rule runs "with no baseline".
  - An empty store is already no baseline: any violation fails.
  - Deleting it would need `TestShapeTest`, which checks every module's store, to treat research differently.
- **No production code, rule or standard changes.**

## Capabilities

### New Capabilities

### Modified Capabilities
- `test-shape-rules`: research's freeze store is empty too, so no module has frozen helpers left.

## Impact

- `platform-core`'s `ToolCallingFixtures` gains `result(...)`, split out of `returning(...)`, so research's repair-manager test reuses it instead of copying it.
- Test code in `agents/research` (`test`, `integrationTest`, `businessTest`, `testFixtures`), its freeze store, and its `build.gradle` (one `testFixturesApi` line).
- Both business-test runs (`businessTest`, `businessTestHandWrittenLoop`) run in the gate.
