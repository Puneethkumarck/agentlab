## Context

`platform-eval`'s eval package may not depend on Spring or on the platform's model package (ArchUnit), so the runner cannot see the circuit breaker.

## Decisions

- **Opt-in through the constructor.** `new EvalRunner()` and `new EvalRunner(judge)` keep agent 1's graders and never rerun. `new EvalRunner(graders, judge, rerun)` takes all three. An empty grader list is rejected, since every case would pass.
- **Metrics are a default method on `Grader`**, `metrics(evalCase, run)`, empty by default, so agent 1's graders do not change. Two graders giving the same name is an error. A metric that does not apply is left out, never 0: precision with nothing selected has no value.
- **A switch is the fallback model's ID among the models the run records.** "More than one model" would miss a run that started with the circuit open. A target must therefore list the fallback model also when its calls there failed.
- **The wait is a port**, `PrimaryModel.awaitClosedCircuit(maxWait)`, which returns whether the circuit is closed. The runner never sleeps, and the wait is not part of the rerun's latency.
- **One result per case.** The rerun replaces the first run, which is neither graded nor judged. `CaseResult.cost()` stays the cost of the run that counts, so the mean cost compares like with like; `spent()` adds the dropped run and is what the cost cap counts.
- **The cap is checked before the wait.** When the first run already takes the total above the cap, it is kept as the case's result and the eval run stops as today.

## Risks

- **An idle circuit does not close by itself.** Checked with Resilience4j 2.4.0 and settings like ours: after its open time the breaker stays `OPEN` until a call arrives, and closes after 5 successful calls. An eval is its own only traffic, so an implementation of the port that only polls the state always runs out of time. It has to make trial calls (paid) or be given another rule. That choice belongs to #96 and is noted there; no polling implementation ships here.
