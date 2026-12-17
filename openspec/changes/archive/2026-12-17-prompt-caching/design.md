# Design

## Context

Both loops build their options through `ModelOptionsFactory.forResearch()`; its Anthropic branch returns `AnthropicChatOptions`. Spring AI 2.1 has `AnthropicCacheOptions` with an `AnthropicCacheStrategy` (`NONE`, `SYSTEM_ONLY`, `TOOLS_ONLY`, `SYSTEM_AND_TOOLS`, `CONVERSATION_HISTORY`); with `SYSTEM_AND_TOOLS`, `CacheEligibilityResolver` puts `cache_control` on the system block and on the last tool. The system prompt is static per prompt version (the date sits in the user message), tools are registered in a fixed order, and the final-answer repair and tool loop only append messages. `ModelFallbackAdvisor` builds the fallback options with `options.mutate().model(...)`.

## Goals / Non-Goals

**Goals:** cache the system prompt and tools on every Anthropic call of both loops and on the fallback model; prove it on the wire.

**Non-Goals:** caching conversation history or tool results; a 1-hour TTL; changing the run budget, which counts total tokens including cache reads.

## Decisions

- **`SYSTEM_AND_TOOLS`, fixed in the factory.** Two breakpoints out of four, covering the whole stable prefix. `CONVERSATION_HISTORY` would also cache the growing history, but runs are short (a handful of calls) and the issue asks for the prefix only. Not a property: `ResearchProperties` lives in `application.config`, which must not name caching (AG-M2); there is no need to switch it off per environment.
- **Default 5-minute TTL.** A run lasts seconds; repeated questions within five minutes also hit. A 1-hour write costs 2x input instead of 1.25x.
- **Proof on the wire, not in options.** A business test (run under both loops by the existing `businessTestHandWrittenLoop` task) reads the Messages API request bodies: `cache_control` on the last `system` block and the last tool, identical `system` and `tools` across calls, and the message-prefix rule. That also proves the options survive `ChatClient`'s option merge and `mutate()` on the fallback path, which the unit test cannot.
- **Stub builder `AnthropicStubs.withCacheUsage(reply, read, write)`**, alongside `withUsage`.

## Risks / Trade-offs

- [The system block turns from a string into an array of blocks on the wire] → existing tests that read `system` are listed in the tasks and run in the narrow checks.
- [The cache write costs 1.25x input on the first call of a run] → a run with a single call pays 25% more on its prefix; the seed set's runs make two or more calls, so the eval cost per task should fall. Measured by the owner's eval run.
- [Spring AI's eligibility resolver skips content under a minimum length] → the wire test fails if the markers are missing.
