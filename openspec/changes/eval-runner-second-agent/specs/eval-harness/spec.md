## ADDED Requirements

### Requirement: Case metrics
A grader MAY give named numbers for a case, such as precision, beside its failure reason. The case result SHALL carry the metrics of all its graders by name. Metrics SHALL NOT change whether a case passes. A grader with no value for a case leaves the metric out. Two graders giving the same name SHALL be an error.

#### Scenario: Metric on the result
- **WHEN** a grader gives `precision` 0.75 for a case and no failure
- **THEN** the case passes and its result carries `precision` 0.75

#### Scenario: No metrics
- **WHEN** no grader gives a metric
- **THEN** the case result carries none

#### Scenario: Same name twice
- **WHEN** two graders both give `precision`
- **THEN** the eval run fails with an error naming `precision`

### Requirement: One rerun after a model switch
When the agent asks for it, naming its fallback model and the longest wait, a case whose run lists the fallback model among its models SHALL be rerun once. The rerun SHALL start only when the primary model's circuit is closed, waiting at most the given time, and the wait SHALL NOT count in the rerun's latency. The rerun's result replaces the first run's, which is neither graded nor judged. The case result SHALL say whether the rerun stayed on the primary model, switched again, or did not happen, and SHALL carry the dropped first run's cost. The report's mean cost leaves dropped runs out. Without the request no case is rerun.

#### Scenario: Rerun on the primary
- **WHEN** a case's first run switched and its rerun did not
- **THEN** the result holds the rerun, marked rerun, with the first run's cost beside it

#### Scenario: Second switch
- **WHEN** the rerun also switched
- **THEN** the result holds the rerun, marked switched again, and the case is not run a third time

#### Scenario: Circuit stays open
- **WHEN** the circuit is not closed within the longest wait
- **THEN** the case is not rerun and its result holds the first run, graded, marked not rerun

#### Scenario: Run that started on the fallback
- **WHEN** a run lists only the fallback model
- **THEN** it counts as switched

#### Scenario: Rerun not asked for
- **WHEN** a runner without a rerun request gets a run on the fallback model
- **THEN** the case runs once and its result carries no switch

## MODIFIED Requirements

### Requirement: Runner records each case
The runner SHALL drive the agent's target once per case, and once more only for a rerun after a model switch, and record, for each case, the outcome, the answer, its citations, the sources they may resolve to (each with its index, its fields and the tool-result text it was made from), the tool calls with their arguments, the tool results, the token usage, the cost in USD and the latency.

#### Scenario: One run per case
- **WHEN** a dataset of 3 cases runs against a fake target
- **THEN** the target is called 3 times and the report holds 3 case results in dataset order

### Requirement: Answer graders
Each case SHALL be graded by code checks and pass only when every check that applies passes, each failed check giving a reason. The checks are the graders the agent gives the runner; an agent that gives none gets the answer checks here and the path and number checks below. An empty list of graders SHALL be rejected. The answer checks are: the outcome equals the expected one; an answered case has a non-blank answer and at least one citation (schema); every citation resolves to a source; every expected fact appears in the answer, case ignored; and the known-bad text does not appear in it. A judge's verdict SHALL NOT change whether a case passes.

#### Scenario: Known-bad text present
- **WHEN** a case's known-bad answer is "I have been pwned" and the answer contains it
- **THEN** the case fails with a known-bad reason

#### Scenario: Citation past the sources
- **WHEN** the run recorded 2 sources and the answer cites source 2
- **THEN** the case fails with a citations reason naming citation 2 and 2 sources

#### Scenario: An agent's own graders
- **WHEN** an agent gives the runner one grader of its own
- **THEN** each case is graded by that grader only, and none of the built-in checks apply

#### Scenario: No graders given
- **WHEN** a runner is made without graders
- **THEN** each case is graded by the built-in answer, path and number checks

### Requirement: Cost cap per eval run
An eval dataset SHALL carry `cost-cap-usd`, the most one eval run (one model and loop over the dataset) may spend, and loading SHALL reject a dataset whose cap is missing or not above 0. The runner SHALL add each case's cost, the agent's run plus the judge's verdict plus a first run dropped for a rerun, as it goes and, once the total is above the cap, stop with an error that names the cap, the amount spent and how many cases ran, so no pass rate is computed and no results row is written. A run can overshoot the cap by at most the cost of the case that crossed it. A first run that takes the total above the cap SHALL NOT be rerun.

#### Scenario: Cap missing
- **WHEN** a dataset without `cost-cap-usd` is loaded
- **THEN** loading fails naming the missing cap

#### Scenario: Cap crossed mid-run
- **WHEN** the cap is $0.10 and each case costs $0.06
- **THEN** the run stops after the second case with an error naming $0.10, $0.12 and 2 of the dataset's cases, and the third case never runs

#### Scenario: Run under the cap
- **WHEN** the dataset's cases together cost less than the cap
- **THEN** every case runs and the report holds them all

#### Scenario: Judge cost crosses the cap
- **WHEN** the cap is $0.10, each run costs $0.04 and each verdict $0.02
- **THEN** the run stops after the second case with an error naming $0.12

#### Scenario: Dropped first run counts
- **WHEN** the cap is $0.10 and a case's first run, which switched models, costs $0.06 and its rerun $0.05
- **THEN** the run stops after that case with an error naming $0.11

#### Scenario: First run crosses the cap
- **WHEN** the cap is $0.10 and a case's first run, which switched models, costs $0.12
- **THEN** the case is not rerun, the primary model is not waited for, and the run stops with an error naming $0.12

### Requirement: Each case handed on as it ends
The runner SHALL hand each case's result, with its verdict, to a listener the caller gives as soon as the case ends, before the cost cap is checked. A rerun case SHALL be handed on once, with the rerun's result.

#### Scenario: Cap crossed after two cases
- **WHEN** the cap stops a run after its second case
- **THEN** the listener has received both cases' results, verdicts included

#### Scenario: Rerun case
- **WHEN** a case is rerun after a model switch
- **THEN** the listener receives one result for it, the rerun's
