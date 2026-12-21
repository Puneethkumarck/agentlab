## 1. Platform

- [ ] 1.1 `RunSpan.tag` and `StageInput.drafts`, with a test

## 2. Domain

- [ ] 2.1 `Variant.EVALUATOR_OPTIMIZER`, `Review`, `ScoredDraft`, `EditorVerdict`; a unit test for every rule

## 3. Engine

- [ ] 3.1 Writer and editor prompts, filled in one pass; limits and pass mark
- [ ] 3.2 `EvaluatorWorkflow`; unit tests for each way a run ends and for a resume after a switch to the fallback model
- [ ] 3.3 The verdict on the run span

## 4. Scripted business tests

- [ ] 4.1 Passed at once, passed after a rewrite, never passed, nothing in scope, invalid draft and review, budget hit in the loop, request shape and fencing, trace
- [ ] 4.2 Resume after an outage in the loop without repeating a call

## 5. Documentation

- [ ] 5.1 README with its picture chapter, ERRORS, CONTEXT, THREAT-MODEL, the root README and the figures

## 6. Eval and recording

- [ ] 6.1 Editor metrics in the eval; the variant's scenarios and checks, with unit tests; the replay tests
- [ ] 6.2 Paid fixture-day eval (cap $3); its row and its README lines
- [ ] 6.3 The recording by the owner, or with the owner's approval; business tests replay it; what it showed, in the README
