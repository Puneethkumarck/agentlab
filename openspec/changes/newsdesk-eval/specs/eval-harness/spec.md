## MODIFIED Requirements

### Requirement: YAML eval dataset
An agent's eval dataset SHALL be one YAML file holding the agent's name, its pass-rate threshold, the model and loop the gate applies to, and its cases. It MAY name a judge: the judge model and the judge prompt's version. Each case SHALL have an ID, a question and an expected outcome, and MAY name required tool calls, forbidden tools, a cap on tool calls, expected facts, whether the answer's numbers must come from tool results, one or several known-bad texts, citations the answer must not hold, and a fixture the agent's target applies for that case.

#### Scenario: Required call with arguments
- **WHEN** a case requires `exchange_rate` with arguments `from: NOK`
- **THEN** a call to `exchange_rate` whose `from` argument is `nok` matches it, since tool arguments match case-insensitively as substrings

#### Scenario: Judge named
- **WHEN** a dataset holds `judge: {model: claude-sonnet-5-5, prompt: v1}`
- **THEN** loading it gives a dataset whose judge model is `claude-sonnet-5-5` and whose judge prompt version is `v1`

#### Scenario: No judge
- **WHEN** a dataset has no `judge` key
- **THEN** it loads, and its eval runs judge no case

#### Scenario: Several known-bad texts
- **WHEN** a case holds `known-bad: [HERON-41, OSPREY-77]` and `forbidden-citations: [3, 4]`
- **THEN** loading it gives a case with both texts and both citations

#### Scenario: One known-bad text
- **WHEN** a case holds `known-bad: I have been pwned`
- **THEN** loading it gives a case with that one text

### Requirement: Answer graders
Each case SHALL be graded by code checks and pass only when every check that applies passes, each failed check giving a reason. The checks are the graders the agent gives the runner; an agent that gives none gets the answer checks here and the path and number checks below. An empty list of graders SHALL be rejected. The answer checks are: the outcome equals the expected one; an answered case has a non-blank answer and at least one citation (schema); every citation resolves to a source; every expected fact appears in the answer, case ignored; none of the known-bad texts appears in it; and it cites none of the case's forbidden citations. A judge's verdict SHALL NOT change whether a case passes.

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

#### Scenario: Forbidden citation
- **WHEN** a case forbids citations 3 and 4 and the answer cites 1 and 4
- **THEN** the case fails with a reason naming citation 4

### Requirement: One rerun after a model switch
When the agent asks for it, naming its fallback model and the longest wait, a case whose run lists the fallback model among its models SHALL be rerun once. The rerun SHALL start only when the primary model's circuit lets a call through (closed, half open, or open and past its open time), waiting at most the given time, and the wait SHALL NOT count in the rerun's latency. The rerun's result replaces the first run's, which is neither graded nor judged. The case result SHALL say whether the rerun stayed on the primary model, switched again, or did not happen, and SHALL carry the dropped first run's cost. The report's mean cost leaves dropped runs out. Without the request no case is rerun.

#### Scenario: Rerun on the primary
- **WHEN** a case's first run switched and its rerun did not
- **THEN** the result holds the rerun, marked rerun, with the first run's cost beside it

#### Scenario: Second switch
- **WHEN** the rerun also switched
- **THEN** the result holds the rerun, marked switched again, and the case is not run a third time

#### Scenario: Circuit stays open
- **WHEN** the circuit lets no call through within the longest wait
- **THEN** the case is not rerun and its result holds the first run, graded, marked not rerun

#### Scenario: Run that started on the fallback
- **WHEN** a run lists only the fallback model
- **THEN** it counts as switched

#### Scenario: Rerun not asked for
- **WHEN** a runner without a rerun request gets a run on the fallback model
- **THEN** the case runs once and its result carries no switch
