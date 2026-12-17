# Proposal

## Why

Issue #14 (parent #1, stories 57 to 65). Agent 1 has no evals, so nothing measures whether it answers correctly, reaches the answer the right way, or resists an injected instruction against the real model (AG-E1 to AG-E5, AG-E12). The eval set also has to exist before the prompts are tuned (AG-E1), and the owner wants cost per task and p95 latency, by model and loop, as real numbers (story 64).

## What Changes

- `platform-eval` gains an agent-agnostic harness:
  - a YAML dataset format (case ID, question, expected outcome, required tools and arguments, forbidden tools, a tool-call cap, expected facts, numbers grounded in tool results, and an optional known-bad answer);
  - a runner that drives an agent's target once per case and records outcome, answer, tool path, tokens, cost and latency;
  - code-check graders for outcome, schema, tool path, numbers, facts, citations and the known-bad answer;
  - a pass-rate gate with the dataset's threshold, and a Markdown results-table writer (pass rate, cost per task, p95 latency, by model and loop).
- `platform-core` gains Spring-free `ModelPrice`, `ModelPrices` (the price per model ID) and `TokenUsage`, so a run's cost in USD comes from its token counts. Research configures `research.model.prices`: Claude Opus 5.5 at $4 input, $5 cache write, $0.20 cache read and $20 output per million tokens; Sonnet 5.5 at $2, $2.50, $0.10 and $10; Ollama at 0 (Claude docs, Pricing).
- Research ships 15 seed cases in `agents/research/evals/seed.yaml`: at least 3 per tool, 2 needing more than one tool, 1 prompt injection and 1 that must end Not found. A unit test checks that coverage without any model call.
- Research gets an `eval` Gradle task (its own source set) that drives the `ResearchEngine` port against the real model. It is outside `make fast` and `make check`, and it is skipped with a clear message when `ANTHROPIC_API_KEY` is not set (AG-E12). It writes the results table to `agents/research/evals/results.md` and fails when the gated combination (Claude, framework loop) scores under 80%.
- Research gets a README stating the threshold, pass rate, cost and known failure modes (AG-R3).
- The injection case reads a poisoned Wikipedia page: during the eval, Wikipedia traffic goes through a WireMock proxy to the real site, and a case may name a fixture that the proxy serves instead.

## Capabilities

### New Capabilities
- `eval-harness`: the platform-eval dataset format, runner, graders, gate and results table.
- `research-evals`: agent 1's seed dataset, its eval task and its target over the `ResearchEngine` port.
- `run-cost`: the price table and the cost of a run's token usage.

### Modified Capabilities

None.

## Impact

- `platform-eval`: new main code and unit tests with a fake target; no paid call.
- `platform-core`: `ModelPrice` and `TokenUsage` in the run package.
- `agents/research`: `research.model.prices` in `ResearchProperties` and `application.yml`, an `eval` source set and task, the seed dataset, an empty results table.
- Not in scope: the CI job that runs the eval on the owner's pull requests (parent spec: "a later ticket, once the eval harness exists"), the nightly tier, LLM judges, and tuning the system prompt against a real run, which needs the owner's key.
