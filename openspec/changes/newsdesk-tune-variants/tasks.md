## 1. The eval reads captured days

- [x] 1.1 `EvalPlan`: the named sets, their files and corpus, and the refusal without `NEWSDESK_CORPUS_DIR` (unit test first)
- [x] 1.2 `evals/development-day.yaml` and `evals/development-day-results.md`; `NewsdeskEval` takes the set

## 2. Tuning

- [x] 2.1 Round 1: all six variants on the development day with the prompts as they are
- [x] 2.2 `relevance-rule/v3` (v2 is #239's) with paraphrased borderline examples; the prompt tests cover it for every variant and check that it holds no fixture item's text
- [x] 2.3 Round 2: every kind of item goes right, so round 3 is not run
- [x] 2.4 Token budgets, timeouts, the concurrency cap and the pass mark from the last round
- [x] 2.5 The fixture-day eval for all six variants

## 3. Docs and recordings

- [x] 3.1 README: how the numbers were set, the development-day command, the new fixture-day results
- [x] 3.2 `PAYMENTS` leaves `Topic` in the commit that brings the new recordings; the owner records the model replies again; business tests replay them

## 4. From the review

- [x] 4.1 A stored digest that can no longer be read counts as none (integration test first)
- [x] 4.2 The item of 2026-03-24 that only the settlement-network clause decides is no longer like an example in the rule; the fixture-day eval again
