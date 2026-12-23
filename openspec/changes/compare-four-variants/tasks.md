# Tasks

## 1. The comparison

- [ ] 1.1 Tests: runs of either set, a run that mixes them, a run that lacks a question, too few runs of one set, `langgraph` among them
- [ ] 1.2 Tests: the two rules (equal, one fewer, two fewer, a deciding one lost; better, worse, tie on the new deciding questions only)
- [ ] 1.3 Compare four variants over two sets, with a table for each set and one for all

## 2. Lines of code

- [ ] 2.1 Tests: what counts as a line; every listed file exists and is listed once; every file `langgraph` alone uses is listed
- [ ] 2.2 The report shows them

## 3. Restored reasoning

- [ ] 3.1 Tests: a resumed run with the same reasoning, no reasoning at all, a refusal hidden by the fallback model
- [ ] 3.2 `--stop-and-resume=<question>`

## 4. The paid runs

- [ ] 4.1 One question of `langgraph`, stopped and resumed
- [ ] 4.2 One run of `graph` on the 12, from which the rest is estimated against $15
- [ ] 4.3 Three runs of `langgraph` on the 37, and three of each variant on the 12

## 5. The result

- [ ] 5.1 `evals/comparison.md`, ADR-0004, README
