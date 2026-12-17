# Proposal

## Why

The first real-model eval (2026-12-17) showed 0 cache-read tokens on every call of agent 1, with about 2,300 prompt tokens of system prompt and tool definitions resent and billed at the full input rate on each call of a run (issue #33). AG-M10 asks for the stable prefix to be cached; Claude Opus 5.5 caches prompts from 512 tokens, so the prefix qualifies.

## What Changes

- Requests to Claude mark the system prompt and the tool definitions as prompt-cache breakpoints (5-minute TTL), under both loops and on the fallback model, so the second and later calls of a run read that prefix from Anthropic's cache.
- The setting lives in the infrastructure adapter's Anthropic options only. It is fixed, not a property: a property would sit in `application.config` and name caching outside the adapter (AG-M2). Other providers (Ollama, OpenAI-compatible) are unchanged.
- No call of a run edits an earlier message; this is asserted on the wire, including after the final-answer repair.
- `platform-test`'s Anthropic stubs gain a builder for a reply that reports cache-read and cache-write tokens.
- Out of scope: caching conversation history or tool results, a 1-hour TTL, and run-budget arithmetic (the budget keeps counting total tokens).

## Capabilities

### New Capabilities

- `prompt-caching`: which part of a model request is marked for Anthropic's prompt cache, and the rule that a run never edits a cached prefix.

### Modified Capabilities

- `model-test-support`: the Anthropic stubs can build a reply whose usage reports cache-read and cache-write tokens.

## Impact

- `agents/research`: `ModelOptionsFactory` (Anthropic branch); new business test under both loops; unit test updated.
- `platform-test`: `AnthropicStubs` gains a cache-usage builder.
- Owner follow-up, outside this change's tasks: a key-gated run of `./gradlew :agents:research:eval` to record cache-read tokens in the transcripts and the new cost per task in `agents/research/evals/results.md` and the README (AG-R3). No agent run may call the paid API.
