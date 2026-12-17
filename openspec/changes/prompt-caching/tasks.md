# Tasks

## 1. Test support

- [x] 1.1 Add `AnthropicStubs.withCacheUsage(reply, cacheRead, cacheWrite)` test-first in `platform-test` and verify its unit test passes

## 2. Cache the prefix

- [x] 2.1 Write `PromptCachingBusinessTest`: two calls with the second reply reporting cache-read tokens (markers on system and last tool on both requests, identical system and tools, message-prefix rule), the final-answer repair prefix rule, and the fallback request's markers; verify it fails for the missing markers
- [x] 2.2 Update `ModelOptionsFactoryTest` to expect `SYSTEM_AND_TOOLS` cache options for Anthropic and none for other providers; verify it fails
- [x] 2.3 Set `AnthropicCacheOptions` with `SYSTEM_AND_TOOLS` in the Anthropic branch of `ModelOptionsFactory`; verify the unit test and `PromptCachingBusinessTest` pass under both loops (`businessTest` and `businessTestHandWrittenLoop`)
- [x] 2.4 Run the business and integration tests that read the request's `system` or `tools` (`ModelResilienceBusinessTest`, `ExchangeRateQuestionBusinessTest`, `EvalTargetBusinessTest`, `DefaultChatModelIntegrationTest`) and verify they pass
- [x] 2.5 Note in the research README that the system prompt and tools are prompt-cached, and that the cost line awaits the owner's eval run; verify `make fast` passes

## Workflow follow-up

- Owner-approved eval run done on 2026-12-17 with the owner's key: both loops 15 of 15, $0.0141 per task (was $0.0310); second and later calls read about 2,180 tokens from the cache. `results.md` and the README cost line are updated (AG-R3).
