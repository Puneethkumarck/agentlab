## Why

The regulation agent runs a tool loop with a graph for every question. ADR-0002 left open whether that earns its cost, and fixed the rule before the first run: if the default is not better on the deciding questions, the choice is open again. So far there is one run of each variant, two of them with MiCA alone, which cannot be compared (#255).

## What Changes

- Three saved eval runs of each variant, all with three acts and all 37 questions.
- A free task `:agents:regulation:compareVariants` reads the nine saved runs and writes `agents/regulation/evals/comparison.md`: a question passes at 2 of 3 runs, the deciding questions stand alone, and the questions on which the variants differ are named.
- The comparison states what the rule of ADR-0002 says. When the graph is not better, the choice of the default goes to the owner; this change does not switch it.
- The README explains the agent with pictures and gives threshold, pass rate, cost and known failures. The main README, its road picture and the stack table show agent 4 as built.
- ADR-0002 gets the measured result in a pull request of its own, labelled `ready-for-human`.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `regulation-evals`: adds the comparison of the variants over three runs each.

## Impact

- `agents/regulation`: eval support code, `build.gradle`, `evals/`, README and pictures. Root `README.md` and its pictures. No production code.
- Paid runs: about $2 each, at most $5 a run and $40 in all.
