# Research assistant: threat model

Agent 1 answers one factual question from Wikipedia, Open-Meteo and Frankfurter, and cites its sources. This page covers what can go wrong when a model reads untrusted text, and which control in code stops each threat (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the question, and everything the four tools fetch: article text, search snippets, place names, weather values and exchange rates.
- **Trusted:** the system prompt, the tool definitions, the code that builds sources and validates the answer, and configuration.
- **Out:** the HTTP response (answer, citations, sources), logs, traces, metrics and the audit log.
- **Not held:** no user accounts, no sessions, no memory between questions, no database and no secrets other than the model API key, which never enters a prompt.

## The lethal trifecta (AG-G2)

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Every question and every fetched page is untrusted. |
| Private data | **No** | The agent stores nothing and reads no private source. The input guard refuses a question carrying PII or a secret, so none enters a run. |
| Outbound channel | **Limited** | The only way out is read-only GET lookups to three fixed hosts. A model could put text in a search query, but it holds no private data to leak. There is no write tool, email, webhook or arbitrary URL fetch. |

The agent holds one leg, untrusted content, so an injection can at worst spoil one answer. Adding a private data source or a tool that writes to, or fetches, an arbitrary destination would add a second leg and needs a new threat model first.

## Threats and controls

| Threat | What it looks like | Controls in code | Tests |
| --- | --- | --- | --- |
| Prompt injection | A page or the question says "ignore previous instructions", or tries to close a fence with `</tool_result>` | The question and every tool result are fenced with `&`, `<` and `>` escaped (`Fence`, `FencingToolCallingManager`), and system prompt v5 names both fences as data. The input guard refuses injection markers in the question before any model call. The output guard refuses a reply whose text or `final_answer` repeats them. | `PromptInjectionBusinessTest`, `GuardrailsBusinessTest`, `InjectionMarkerGuardTest`, `FenceTest` |
| Excessive agency | Injected text steers the model into calls the question does not warrant | Four read-only tools with typed arguments; no tool changes state, so AG-G5 approval gates do not apply. Each run is bounded by steps, tokens, time and stagnation. Sources and citations are built and checked by code. | `PromptInjectionBusinessTest` (exact tool calls, no Frankfurter call), `RunLimitsBusinessTest` |
| Data leaks | PII or a secret reaches an answer, a log line, a span, a metric or an error message | The input guard refuses PII and secrets in the question, and the output guard refuses them in a reply. `PiiMasker` masks every log line and exception text (logback converters), observation key values, meter tags and tool error messages. Spring AI's prompt, completion and tool-content capture is off. | `GuardrailsBusinessTest`, `MaskingConvertersTest`, `MaskingFiltersTest`, `ObservabilityIntegrationTest`, `TelemetryDefaultsEnvironmentPostProcessorTest`, `ToolErrorProcessorTest` (platform-core), `ToolErrorConfigurationTest` |
| Memory poisoning | Injected text persists and steers later runs | Not applicable: each question is its own run, with no memory or store between runs. Caches hold only tool responses, keyed by arguments, and are re-fenced on every use. | n/a |
| Guard failure | A guard throws or hangs, and the request goes through unchecked | Guards fail closed: an exception or a guard that outlasts `agentlab.guard.timeout` ends the run `GUARD_TRIPPED` (`AGL-RES-0010`). | `GuardrailsTest`, `GuardrailsBusinessTest` (each guard taken down at input and at output) |

Every guard decision and every run stop is written to the `agentlab.audit` log as one JSON event with the run ID, the guard, its verdict and the rule that matched. The checked text is never logged (AG-G9).

## Known limits

- Questions about injection itself pass on purpose ("What is a system prompt?", "What is an iOS jailbreak?"); only phrasing that tries to act on the model is refused.
- The guards are cheap pattern checks, not a classifier. A rephrased injection gets past them, so fencing, read-only tools and containment are the real defence. The prompt-injection eval case (#14) measures resistance on the real model.
- An answer that quotes a public email address or phone number from an article is refused as a PII leak. That is accepted for agent 1.
- PII is found by shape (email, phone, card, IBAN, US SSN, key formats), never by name.
