## Context

#45 and #48 moved observability and model access into `platform-core` as auto-configurations. The tool-error contract is the next piece research holds that any agent needs. Research passes its tools per request (`ChatClient.tools(...)` in the framework loop, `toolCallbacks(...)` in the hand-written one); `spring.ai.tools.resolution.fallback.enabled: true` sends a tool name the request does not hold to the `ToolCallbackResolver` bean, which receives only the name.

## Goals / Non-Goals

**Goals:** the generic code lives once in `platform-core`; the unknown-tool reply lists what the agent really offers; research's tool results stay byte-for-byte the same.

**Non-Goals:** moving the HTTP error codes (`AGL-RES-0001`–`0011`) or `ERRORS.md`; moving `RepairingToolCallingManager` (research's own code 108); changing any fix text.

## Decisions

- **The prefix comes from a `ToolErrorCodes` bean, not a property.** Research needs code 108 as a constant in static helpers (`RepairingToolCallingManager.error`, the reminder text both loops share). A property would put `RES` in two places. `ResearchToolErrors.CODES = new ToolErrorCodes("RES")` holds it once; `ToolErrorConfiguration` exposes it as the bean. The auto-configuration is `@ConditionalOnBean(ToolErrorCodes.class)`, so platform test apps with no tools get none of it. The prefix must match `[A-Z]+`, the pattern `MeteredToolCallingManager` counts.
- **Rules are a `ToolErrorRules` bean, an ordered list of `ToolErrorRule(types, code, fix)`.** First match wins, as now. Several `ToolErrorRules` beans are concatenated in bean order. No match gives code 107 with the masked "The <tool> tool failed" message and a warn log, as now.
- **The unknown-tool resolver lists `ToolCallbackProvider` beans' callbacks, then `ToolCallback` beans, by name, without duplicates**, read on each call so that bean creation order does not matter. Research registers one provider, `ResearchTools`, and both loop adapters take their callbacks from it, so the list cannot drift from what the model is offered. Its order is fixed in code (exchange rate, Wikipedia search and page, weather, final answer), which is what the reply listed before; the business test that asserts the reply checks it.
- **Back-off:** the processor backs off on any `ToolExecutionExceptionProcessor` bean, the resolver on any `ToolCallbackResolver` bean; both are ordered before Spring AI's `ToolCallingAutoConfiguration`, whose own beans are `@ConditionalOnMissingBean`.
- **`ToolError` keeps its JSON shape** (`{"error":{"code","message","fix"}}`). Moving the record changes no field name.

- **The resolver fails startup when it could never work (code review).** Spring AI asks a `ToolCallbackResolver` only when `spring.ai.tools.resolution.fallback.enabled` is true, so the resolver's bean method requires it; the property stays in the agent's config rather than a platform default, because with Spring AI's own resolver it would make any resolvable bean tool callable. A startup check also fails when no tool bean is registered, which would give the model an empty list.

## Risks / Trade-offs

- The reply lists every registered tool, not the ones a request offered. An agent that offers different tools per route (AG-T2) would list tools a request did not hold; research offers the same five on every run.

- `ToolCallbacks.from(wikipediaTools)` orders its two methods by reflection. The previous request already relied on this order, and the business tests fail if it changes.
- An agent that forgets its `ToolErrorCodes` bean gets Spring AI's default processor silently. A later agent's ArchUnit or startup test would show it; one bean is a small thing to forget.
