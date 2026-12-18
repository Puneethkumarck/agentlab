## Why

The root build sets `ANTHROPIC_API_KEY`, `OPENAI_API_KEY` and `NVIDIA_API_KEY` to `""` in every `Test` task. Spring AI 2.1 treats an empty key as a credential, so an auto-configuration that fails startup only when a key is unset passes every test and fails in a container. #13 hit exactly that with the OpenAI decision model (`docs/upstream/spring-ai-openai-decision-model-on-by-default.md`). Issue #42.

## What Changes

- Every `Test` task removes the three provider keys from its environment instead of blanking them, so a test starts the Spring context the way production does with no key, and still never sees a real key.
- A unit test and an integration test assert the three keys are absent from the test JVM's environment, so blanking or forwarding them again fails a gate; `make fast` and `make check` export decoy keys so this holds where no real key is exported, and each `Test` task takes the names of the keys left in its environment as an input, so the guards rerun on such a change.
- With `spring.ai.model.decision: none` removed, `HealthIntegrationTest` fails at startup on `openAiDecisionModel`; this is shown in the pull request, not kept as a test.
- The `check pending: #42` part of the #13 learnings entry is deleted, and the upstream report's "Not covered" note is updated.

## Capabilities

### New Capabilities

### Modified Capabilities
- `ci-gates`: adds the requirement that tests run with provider keys unset.

## Impact

`build.gradle` (root `Test` configuration), `Makefile`, one new test in `platform-core` and one in `agents/research` `integrationTest`, `docs/agents/learnings.md`, `docs/upstream/spring-ai-openai-decision-model-on-by-default.md`. Standards AG-G8 and AG-X1 say the build "blanks" keys; changing a standard's wording goes to a `ready-for-human` issue (#55), not this pull request.
