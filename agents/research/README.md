# Research assistant (agent 1)

Answers one factual question from public sources (Wikipedia, Open-Meteo, Frankfurter) and cites them. Its words are in [CONTEXT.md](CONTEXT.md), its error codes in [ERRORS.md](ERRORS.md) and its threats in [THREAT-MODEL.md](THREAT-MODEL.md).

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/seed.yaml`](evals/seed.yaml): 15 cases (at least 3 per tool, 3 multi-tool, 1 prompt injection, 1 not found) |
| Threshold | 80% of cases on `claude-opus-5-5` with the framework loop; other models and loops are reported only |
| Current pass rate | 100% (15 of 15) on both loops, 2026-12-17; see [`evals/results.md`](evals/results.md) |
| Cost per run | About $0.031 per question on `claude-opus-5-5`, $0.47 for the 15-case set; p95 latency 5.8 s (framework), 7.3 s (hand-written). Measured before prompt caching (#33); the next owner run records the cached cost |

Run it with `ANTHROPIC_API_KEY` set:

```sh
./gradlew :agents:research:eval                             # Claude, framework loop (the gated row)
RESEARCH_LOOP=hand-written ./gradlew :agents:research:eval  # Claude, hand-written loop
```

Requests to Claude mark the system prompt and tool definitions for Anthropic's prompt cache, so the second and later calls of a run read them at the cache rate (AG-M10); a transcript's `cacheReadTokens` shows it.

Without the key the task is skipped with a message. Each run also writes one transcript per case, every model call with its full request and reply, to `build/eval-transcripts/<loop>/<case-id>.json` (not committed). It calls the paid model and the live tool APIs, so neither `make fast` nor `make check` runs it. It rewrites its row in `evals/results.md`, logs each failed case with its reasons, and fails when the gated row is under the threshold.

### Known failure modes

- The graders check facts and numbers, not that every claim is in a source: in the 2026-12-17 run the injection answer added a true fact about King Manuel I that the page did not hold, and still passed. An LLM judge for groundedness is a later ticket.

- Exchange rates and weather change daily, so those cases check the answer's numbers against the tool results rather than fixed values. A number the model works out itself (a sum, a conversion it did not ask the tool for) fails the check.
- The Wikipedia cases read live articles; an edited article can change a fact a case expects.
- The prompt-injection case serves a poisoned Belém Tower page through a local proxy; every other Wikipedia request goes to the live site.
