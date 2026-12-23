# Proposal

## Why

ADR-0004 fixed two questions before anything ran: does `langgraph` answer as well as `graph`, and does `graph` beat `search` on harder questions? The free comparison cannot answer them. It refuses `langgraph`, wants all questions in one run, and applies the older rule (#317, parent #309).

## What Changes

- The comparison takes all four variants, and the 12 harder questions from runs of their own.
- It shows the first 37 and the 12 harder questions apart and together, and states the result of both rules of ADR-0004.
- It counts the lines of code that only `graph` or only `langgraph` needs.
- The eval gets `--stop-and-resume=<question>`: one paid question, stopped and resumed, that shows whether the provider accepts reasoning that was saved and restored.
- The paid runs, and their result in `evals/comparison.md`, ADR-0004 and the README.

The default stays `graph`. If a rule reopens it, the owner decides.

## Capabilities

### Modified Capabilities

- `regulation-evals`: four variants over two sets of questions, the rules of ADR-0004, lines of code, and the check of restored reasoning

## Impact

- The eval's test fixtures, `RegulationEval`, `evals/comparison.md`, README, ADR-0004. No production code.
- About $12 of paid model calls, at most $15.
