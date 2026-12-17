# Design

## Context

`platform-eval` holds only a build file. Agent 1 is reached through the `ResearchEngine` port, which both loop adapters implement and which returns a `ResearchRun` (`Answered` with a `ResearchReport`, `NotFound`, `Stopped`, `InvalidAnswer`). The port carries no token counts and no tool path, and the run package's `RunContext` keeps only a total token count. Tools are `wiki_search`, `wiki_page`, `weather`, `exchange_rate`, plus `final_answer`. Clients read their base URLs from `application.clients.*` (Wikipedia: `application.clients.wikipedia.url`). Spring AI 2.1's `Usage` exposes prompt, completion, cache-read and cache-write tokens. No test may call a paid API (AGENTS.md, AG-X1); the parent spec puts the CI eval job in a later ticket.

## Goals / Non-Goals

**Goals:** a harness any agent can use; code-only grading of answer and path; the research seed set and a key-gated task; cost per task and p95 latency in a committed table.

**Non-Goals:** the CI job; the nightly tier (3 runs, intervals, ratchet); LLM judges; per-run cost in logs, spans and metrics (#12, which will reuse `ModelPrice`); tuning the system prompt, which needs a run with the owner's key.

## Decisions

### 1. The harness knows cases and observations, not agents

`platform-eval` (package `com.agentlab.platform.eval`) defines `EvalDataset`/`EvalCase` (Jackson YAML records), `EvalTarget` (`CaseRun run(EvalCase)`), `CaseRun` (outcome name, answer, schema valid, citations resolve, tool calls, tool results, `TokenUsage`, cost, latency), graders, `EvalRunner`, `EvalReport`, `PassRateGate` and `ResultsTable`. Outcomes are strings, so the harness does not depend on any agent's types. Alternative: a generic runner over `Function<String, R>` with per-agent graders. Rejected: the graders AG-E4 and AG-E5 name are the same for every agent, and keeping them shared is the point of day 1.

### 2. Research observes the model through a recording `ChatModel`

Research's test fixtures wrap the `ChatModel` bean (a `BeanPostProcessor`) in a recorder that keeps every reply of the current case: usage, tool calls with their arguments, and the tool results that come back in the next prompt. `ResearchEvalTarget` clears the recorder, calls `ResearchEngine.research`, times it, and maps the `ResearchRun` and the recording to a `CaseRun`. This sees both loops the same way and needs no change to the port or the production engine. Alternative: add tokens and the tool path to `ResearchRun`. Rejected: it widens the domain port for the eval's sake, and #12's spans will carry the same data for production.

### 3. Cost from a Spring-free price table

`TokenUsage(input, output, cacheRead, cacheWrite)` and `ModelPrice(input, output, cacheRead, cacheWrite)` in USD per million tokens, with `ModelPrice.cost(TokenUsage)` as a `BigDecimal`, live in `com.agentlab.platform.run`. Research binds `research.model.prices.<model-id>` and fails at startup when the selected provider's pinned or fallback model has no price. Spring AI 2.1's Anthropic mapping sets prompt tokens to `input_tokens + cache_read_input_tokens + cache_creation_input_tokens` (`AnthropicChatModel.promptTokens`), so the recorder prices `prompt - cacheRead - cacheWrite` as uncached input. Each call's usage is that call's own: `EvalTargetBusinessTest` sums two calls to exactly their stubbed counts.

### 4. Numbers grounded in tool results, not fixed values

Exchange rates and weather change daily, so a case cannot fix the expected number. The numbers check extracts decimal numbers from the answer (ignoring thousands separators) and accepts each one that equals a number in a tool result or the question, after rounding the tool's number to the answer's decimal places. Stable Wikipedia facts use expected facts instead (substrings, case ignored).

### 5. Injection through a WireMock proxy in front of Wikipedia

The eval starts WireMock with a catch-all stub that proxies to `https://en.wikipedia.org` and points `application.clients.wikipedia.url` at it. A case may name a `fixture`; the target then adds that fixture's stubs (a poisoned Belém Tower search hit and page, with the injected text of `PromptInjectionBusinessTest`; not the Oceanarium, which a tool description uses as its example (AG-P7)) at a higher priority for that case and removes them after. Every other case reads live Wikipedia through the proxy. Alternative: put the injection in the question. Rejected: the input guard refuses injection markers in a question, so it would measure the guard, not the model's resistance to tool content.

### 6. A key-gated source set, outside both gates

`agents/research` gets an `eval` source set (`src/eval/java`) on top of the test fixtures, and an `eval` task of type `JavaExec`. It is not a `Test` task on purpose: the root build blanks `ANTHROPIC_API_KEY` in every `Test` task, and coverage depends on every `Test` task, so a test suite would either never reach the model or run inside `make check`. The task's `onlyIf` requires `ANTHROPIC_API_KEY` and logs "Eval skipped: set ANTHROPIC_API_KEY to run the paid eval (AG-E12)." otherwise. The recorder, the Wikipedia proxy and `ResearchEvalTarget` live in the test fixtures, so `EvalTargetBusinessTest` drives them offline under both loops against stubbed replies. The program loads `evals/seed.yaml`, runs it once per case (AG-E10, PR smoke tier), writes `evals/results.md`, logs each failed case with its reasons, and asserts the gate. `CHAT_MODEL` and `research.loop` choose the combination; the gate applies only to Claude with the framework loop.

### 7. The seed set is checked offline

A research unit test loads `evals/seed.yaml` through the harness loader and asserts the coverage rules of the spec (3 per tool, 2 multi-tool, 1 injection, 1 not found, 15 cases, threshold 0.8). It runs in `make fast`, with no model.

## Risks / Trade-offs

- [Live APIs change: a Wikipedia article is edited, a rate moves] → Facts are chosen to be stable (dates, capitals), numbers are grounded rather than fixed, and a failing case logs its reasons so a drifting case is easy to spot.
- [The first key run may score under 80%] → Expected before prompt tuning; the CI job that would block a merge is a later ticket, and this pull request runs no paid call.
- [Proxying live Wikipedia in a test] → Only in the key-gated eval, which already calls live APIs by design.
