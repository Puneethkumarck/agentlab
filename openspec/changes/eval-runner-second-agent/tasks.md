## 1. Graders and metrics

- [ ] 1.1 An agent's own graders replace the built-in ones, an empty list is rejected; unit tests
- [ ] 1.2 Named metrics from `Grader` on `CaseResult`, duplicate names rejected; unit tests

## 2. Rerun after a model switch

- [ ] 2.1 `FallbackRerun` and the `PrimaryModel` port; the runner reruns once and the result says what happened; unit tests
- [ ] 2.2 The cost cap counts the dropped first run and is checked before the wait; the mean cost leaves it out; unit tests

## 3. Record it

- [ ] 3.1 Case metric and Rerun in `platform-core/CONTEXT.md`; note the circuit finding on #96; run the fast gate
