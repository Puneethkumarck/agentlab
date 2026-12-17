# Design

## Context

No module has production code yet. The ArchUnit rules from #3 hold every class: no Spring AI, provider SDK or Jackson in domain or application, Spring AI wiring in infrastructure, adapters implement domain ports, no comments. Spring AI 2.1.0 is on the classpath with the Anthropic (Java SDK based), Ollama and OpenAI starters.

## Goals / Non-Goals

**Goals:** one answered exchange-rate question through every layer, with the loop ending on `final_answer`, and test support later issues reuse.

**Non-Goals:** repair re-prompt, not found, budgets and stop rules, the hand-written loop, tool error codes, caching (#5 to #9).

## Decisions

- **The loop ends through `returnDirect`.** In 2.1.0, `ToolCallingAdvisor.adviseCall` checks `ToolExecutionResult.returnDirect()` after executing a round of tool calls. When it is true, it builds the response from the tool results and leaves the loop without another model call (read from the 2.1.0 bytecode; Context7 was out of quota). `final_answer` is `@Tool(returnDirect = true)`. `DefaultToolCallingManager` sets `returnDirect` only when every tool in the round has it, so a round mixing `final_answer` with another tool continues the loop; the final answer is still captured. The first apply task is a kept test proving a two-turn conversation makes exactly two model calls.
- **Per-run state through `ToolContext`.** Tool beans are singletons, so the adapter creates a `RunContext` (holding the domain `RunSources` and a final-answer holder) per run and passes it in the tool context; tools add sources and the final-answer tool stores its typed argument. Nothing parses the returned text.
- **`final_answer` schema from a record holding only answer text and citation indexes** (`FinalAnswerArguments` in infrastructure, with schema descriptions as annotations), registered as a `FunctionToolCallback` with that record as its input type and `returnDirect` metadata, so the record's fields are the schema's top-level properties. It is mapped to the domain `FinalAnswer`; a missing field maps to an empty value that validation rejects. Sources never appear in the schema, so the model cannot write one. Domain records carry no annotations: #3's rules ban Jackson and Spring AI there.
- **`exchange_rate(from, to, date?, amount?)`.** The parent spec lists `(from, to, date?)`; `amount` is added so conversion runs in code (AG-M9) instead of the model multiplying.
- **Frankfurter adapter** follows Architecture Standards' client rules on `RestClient`: base URL from `application.clients.frankfurter.url` (`FRANKFURTER_URL`), 2 s connect and 5 s read timeouts, Spring Framework `@Retryable` on timeout or 5xx (3 attempts), and failures translated into domain exceptions in `domain.exceptions`. The exception message is what the model sees when a tool fails, so it carries no response body.
- **Conversion** multiplies with `BigDecimal` and rounds half-even to the quote currency's default fraction digits. Currency codes are `java.util.Currency`.
- **Fetch time from an injected `Clock`**, so tests can build the expected report whole.
- **Model options per provider in infrastructure.** For Anthropic, `AnthropicChatOptions` with model, `maxTokens`, `effort` and `toolChoice(auto)` set explicitly; other providers get model and `maxTokens` (the generic options carry no effort or tool choice). `CHAT_MODEL` maps to `spring.ai.model.chat`, which the 2.1 autoconfigurations read (Anthropic when missing); `research.model.provider` reads that same property, lower-cased, and picks the pinned ID from `research.model.ids` (AG-M3). A provider with no pinned ID fails at startup.
- **HTTP:** `POST /v1/questions` (Coding Standards' `/v1/{resource}`), request and response records in `com.agentlab.research.api.model`. Error codes `AGL-RES-NNNN` in `application.controller.ErrorCodes`, listed in `agents/research/ERRORS.md`; one `@RestControllerAdvice` returns the base standard's `ApiError`. MapStruct mappers at the controller, tool and Frankfurter boundaries. The controller calls the `ResearchEngine` port directly: AG-H6 keeps a thin domain, so there is no pass-through domain service.
- **Prompt registry** in `platform-core` (`com.agentlab.platform.prompt`): plain classpath loading of `prompts/<id>/<version>.md`. The question goes in its own versioned prompt, `research-question`, fenced in `<question>` tags with `<` and `>` escaped. The adapter logs the run ID with each prompt's ID and version; the business test reads that log line.
- **Test support:** `ScriptedChatModel` in `platform-test` for in-process adapter tests; `SharedWireMock` (one server per JVM, dynamic port, exposed through `@DynamicPropertySource`) and `AnthropicStubs` (WireMock scenario states for successive responses; request bodies read back) for business tests. Stubs are scripted, not recorded, and say so (AG-X6).
- **`businessTest` suite** added to every Java module in the root build, run by `check`, and left out by `PRODUCTION_CLASSES`.

## Risks / Trade-offs

- [Autoconfig defaults injecting `temperature` or other fields] → the request-shape test is written before the adapter is finished.
- [Empty `ANTHROPIC_API_KEY` in tests rejected at startup] → tests set a dummy key property, never a real one.
- [Scripted responses drifting from the real wire format] → stubs follow the SDK's `Message` model; the first recording refresh (AG-X6) replaces them.
