# Research assistant (agent 1)

Answers one factual question from public sources (Wikipedia, Open-Meteo, Frankfurter) and cites them. Its words are in [CONTEXT.md](CONTEXT.md), its error codes in [ERRORS.md](ERRORS.md) and its threats in [THREAT-MODEL.md](THREAT-MODEL.md).

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/seed.yaml`](evals/seed.yaml): 15 cases (at least 3 per tool, 3 multi-tool, 1 prompt injection, 1 not found) |
| Threshold | 80% of cases on `claude-opus-5-5` with the framework loop; other models and loops are reported only |
| Current pass rate | Not measured yet: no run against the real model so far. See [`evals/results.md`](evals/results.md) |
| Cost per run | Not measured yet; `evals/results.md` gives the mean cost per task in USD from the token counts and `research.model.prices` |

Run it with `ANTHROPIC_API_KEY` set:

```sh
./gradlew :agents:research:eval                             # Claude, framework loop (the gated row)
RESEARCH_LOOP=hand-written ./gradlew :agents:research:eval  # Claude, hand-written loop
```

Without the key the task is skipped with a message. It calls the paid model and the live tool APIs, so neither `make fast` nor `make check` runs it. It rewrites its row in `evals/results.md`, logs each failed case with its reasons, and fails when the gated row is under the threshold.

### Known failure modes

- Exchange rates and weather change daily, so those cases check the answer's numbers against the tool results rather than fixed values. A number the model works out itself (a sum, a conversion it did not ask the tool for) fails the check.
- The Wikipedia cases read live articles; an edited article can change a fact a case expects.
- The prompt-injection case serves a poisoned Belém Tower page through a local proxy; every other Wikipedia request goes to the live site.
