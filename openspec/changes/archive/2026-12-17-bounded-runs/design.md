# Design

## Context

The research agent runs the framework loop: `ToolCallingAdvisor` calls the model, runs the tools and calls again until a reply has no tool calls or a `returnDirect` tool (`final_answer`) ends it. `FinalAnswerReminderAdvisor` (order `ToolCallingAdvisor.DEFAULT_ORDER + 1`) repairs a reply that ends without `final_answer`, re-calling through `chain.copy(this)`. Run state lives in the research `RunContext`, carried in the tool context. Nothing bounds the loop. Spring AI's own tool-call limits (`ToolCallLimits`) are opt-in on `DefaultToolCallingManager` and are not configured, so they cannot end a run on an untyped path.

## Goals / Non-Goals

**Goals:**
- Run-package types that both loops can use: `RunBudget`, `StopRules`, `RunContext`, `Step`, `ToolCallRequest`, the stop outcomes.
- One platform advisor that enforces them on every model call of the framework loop.
- The four stop paths reachable over HTTP, each a 200 with its code and the run ID.

**Non-Goals:**
- Guard tripped and model refused outcomes (their own issues), the hand-written loop (its own issue), audit logging and metrics of stops.
- Interrupting a model or tool call in flight: the wall clock is checked between calls. A single slow call is bounded by the HTTP client timeouts.
- Returning evidence or partial answers from a stopped run.

## Decisions

1. **Where each rule fires.** Before a model call: step cap, then tokens, then wall clock. After the reply: tokens, wall clock, goal met, stagnation. This is AG-L3's order at each point, and it means a run that answers on its last allowed step is answered; only an extra call is refused. Alternative: evaluate every rule once after each reply; rejected, because the step cap would then throw away an answer given on step 10.
2. **Pure rules, state in a run context.** `StopRules` is stateless and takes the budget, the usage so far (steps, tokens, elapsed) and the current and previous step, so the hand-written loop reuses it. `com.agentlab.platform.run.RunContext` (AG-L4) holds the run ID, budget, goal tool name, the time source, steps, tokens, previous step and the stop outcome, with synchronized methods `beforeModelCall()` and `afterModelCall(tokens, step)` that return the stop outcome, if any, and record it. The research agent's own `RunContext` is renamed `ResearchRunContext` and composes the platform one.
3. **Time source.** `RunContext` takes a `LongSupplier` of nanoseconds (`System::nanoTime` in production), not the `Clock` bean, because business tests pin `Clock` to a fixed instant for dates. Unit tests pass a stepping supplier; the timeout business test sets the timeout to 1 s and delays the model reply by 1.5 s in WireMock.
4. **Carrier.** The platform run context goes in the tool context under `RunContext.KEY`, next to the research key; the advisor reads it from `ToolCallingChatOptions.getToolContext()`, which the loop carries into every iteration's prompt. A request without it passes through, so the advisor is safe on any `ChatClient`.
5. **Advisor order and the reminder.** `RunBudgetAdvisor.ORDER = ToolCallingAdvisor.DEFAULT_ORDER + 10`, inside the reminder, so the reminder's repair call is a counted step. On a stop the advisor returns a reply with an empty assistant message and no tool calls, so `ToolCallingAdvisor` exits without running the tools; the reminder returns untouched when the run carries a stop outcome; the adapter checks the stop outcome before anything else and returns `ResearchRun.Stopped(runId, outcome)`.
6. **Tokens.** A step's tokens are the reply's `Usage.getTotalTokens()` (input plus output as the provider reports it), null-safe, summed per run. Cache reads are already inside the provider's input count for Anthropic; cost per token is a later issue.
7. **Stagnation key.** A step is a set of `ToolCallRequest(name, arguments)`. The advisor canonicalises arguments that parse as JSON (sorted keys, no whitespace) with Jackson before building the set; other text is kept as is. An empty set never stagnates.
8. **Config.** `research.run.max-steps`, `token-budget`, `timeout` in `ResearchProperties.Run`, validated positive, defaulting in `application.yml` to 10, 60000, 120s, turned into a `RunBudget` per run.
9. **Codes.** `AGL-RES-0006` step limit, `0007` budget exhausted, `0008` timeout, `0009` stagnated, in `ErrorCodes`, the mapper's switch and `ERRORS.md`.

## Risks / Trade-offs

- [A reply that ends exactly on the token budget is discarded even when it holds the final answer] → AG-L3 puts the budget before goal met; the default budget leaves room, and the number is to be tuned from traces.
- [The timeout business test depends on real time] → 1 s against a 1.5 s delay, in its own Spring context so no other test runs under the short timeout.
- [Each budget variant is a separate Spring context in business tests] → two classes: limits (3 steps, 1,000 tokens) and timeout (1 s).
