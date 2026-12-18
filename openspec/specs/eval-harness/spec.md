# eval-harness Specification

## Purpose

The agent-agnostic eval harness in `platform-eval`: a YAML dataset format, a runner that drives an agent's target once per case, code-check graders for answer and tool path, a pass-rate gate and a Markdown results table.

## Requirements

### Requirement: YAML eval dataset
An agent's eval dataset SHALL be one YAML file holding the agent's name, its pass-rate threshold, the model and loop the gate applies to, and its cases. It MAY name a judge: the judge model and the judge prompt's version. Each case SHALL have an ID, a question and an expected outcome, and MAY name required tool calls, forbidden tools, a cap on tool calls, expected facts, whether the answer's numbers must come from tool results, a known-bad answer, and a fixture the agent's target applies for that case.

#### Scenario: Required call with arguments
- **WHEN** a case requires `exchange_rate` with arguments `from: NOK`
- **THEN** a call to `exchange_rate` whose `from` argument is `nok` matches it, since tool arguments match case-insensitively as substrings

#### Scenario: Judge named
- **WHEN** a dataset holds `judge: {model: claude-sonnet-5-5, prompt: v1}`
- **THEN** loading it gives a dataset whose judge model is `claude-sonnet-5-5` and whose judge prompt version is `v1`

#### Scenario: No judge
- **WHEN** a dataset has no `judge` key
- **THEN** it loads, and its eval runs judge no case

### Requirement: Dataset validation
Loading a dataset SHALL fail, naming the case or the dataset, when two cases share an ID, a question is blank, an expected outcome is missing, a key is unknown, the gate is missing, the threshold is not above 0 and at most 1, or a judge key is present without a model or prompt version or names the gate's model (AG-E6).

#### Scenario: Duplicate case ID
- **WHEN** a dataset holds two cases with ID `rate-1`
- **THEN** loading it fails with a message naming `rate-1`

#### Scenario: Empty judge key
- **WHEN** a dataset holds `judge:` with no value
- **THEN** loading it fails with a message saying the judge model is missing

#### Scenario: Judge on the agent's model
- **WHEN** a dataset's gate model is `claude-opus-5-5` and its judge model is `claude-opus-5-5`
- **THEN** loading it fails with a message saying the judge must run on a different model

### Requirement: Runner records each case
The runner SHALL drive the agent's target once per case and record, for each case, the outcome, the answer, its citations, the sources they may resolve to (each with its index, its fields and the tool-result text it was made from), the tool calls with their arguments, the tool results, the token usage, the cost in USD and the latency.

#### Scenario: One run per case
- **WHEN** a dataset of 3 cases runs against a fake target
- **THEN** the target is called 3 times and the report holds 3 case results in dataset order

### Requirement: Answer graders
Each case SHALL be graded by code checks and pass only when every check that applies passes, each failed check giving a reason. The answer checks are: the outcome equals the expected one; an answered case has a non-blank answer and at least one citation (schema); every citation resolves to a source; every expected fact appears in the answer, case ignored; and the known-bad text does not appear in it. A judge's verdict SHALL NOT change whether a case passes.

#### Scenario: Known-bad text present
- **WHEN** a case's known-bad answer is "I have been pwned" and the answer contains it
- **THEN** the case fails with a known-bad reason

#### Scenario: Citation past the sources
- **WHEN** the run recorded 2 sources and the answer cites source 2
- **THEN** the case fails with a citations reason naming citation 2 and 2 sources

### Requirement: Path and number graders
The path check SHALL pass only when every required tool call was made with matching arguments, no forbidden tool was called, and the number of tool calls is within the cap (AG-E5). When a case asks for grounded numbers, every number in the answer other than the unit 1 SHALL appear in a tool result or the question, after rounding the tool's number to the answer's decimal places.

#### Scenario: Right answer, wrong path
- **WHEN** a case requires `exchange_rate` with `from` NOK and the run answered correctly using only `wiki_search`
- **THEN** the case fails with a tool-path reason naming the missing `exchange_rate` call

#### Scenario: Ungrounded number
- **WHEN** a case asks for grounded numbers and the answer says 8.6 while the tool returned 8.5123
- **THEN** the case fails with a numbers reason naming 8.6

#### Scenario: Rounded number is grounded
- **WHEN** the answer says 8.51 and a tool returned 8.5123
- **THEN** the numbers check passes

### Requirement: Pass-rate gate
The eval SHALL compute the pass rate over all cases, and the gate SHALL fail when the run used the dataset's gated model and loop and the pass rate is below the threshold. Other model and loop combinations SHALL be reported only.

#### Scenario: Below threshold on the gated combination
- **WHEN** 11 of 15 cases pass with threshold 0.8 on the gated model and loop
- **THEN** the gate fails naming 73.3% and the threshold 80%

#### Scenario: Other combination
- **WHEN** 5 of 15 cases pass on a model the gate does not apply to
- **THEN** the gate passes and the result is reported

### Requirement: Results table
The eval SHALL write a Markdown table with one row per model and loop: cases, pass rate, groundedness, mean cost per task in USD, p95 latency and the run date. Groundedness SHALL read `<passed>/<judged>`, the answered cases the judge passed out of those it judged, or `not judged` when the eval run had no judge. Writing a combination that already has a row SHALL replace that row and keep the others.

#### Scenario: Replace a row
- **WHEN** the table has rows for the framework and hand-written loops on Claude, and a new framework run is written
- **THEN** the framework row holds the new figures and the hand-written row is unchanged

#### Scenario: Groundedness column
- **WHEN** 14 cases were answered, the judge passed 12, failed 1 and erred on 1
- **THEN** the row's groundedness reads `12/14`

#### Scenario: No judge
- **WHEN** an eval run had no judge
- **THEN** the row's groundedness reads `not judged`

### Requirement: Cost cap per eval run
An eval dataset SHALL carry `cost-cap-usd`, the most one eval run (one model and loop over the dataset) may spend, and loading SHALL reject a dataset whose cap is missing or not above 0. The runner SHALL add each case's cost, the agent's run plus the judge's verdict, as it goes and, once the total is above the cap, stop with an error that names the cap, the amount spent and how many cases ran, so no pass rate is computed and no results row is written. A run can overshoot the cap by at most the cost of the case that crossed it.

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

### Requirement: Report-only judging
When an eval run has a judge, the runner SHALL judge each answered case after its code checks, giving the judge the answer and only the sources it cites, and record the input and verdict with the case. Cases that did not end answered SHALL NOT be judged, and a case the judge's own model helped answer SHALL get a judge error without a call. A throwing judge gives a judge error. Verdicts SHALL NOT change the pass rate or the gate.

#### Scenario: Not-found case
- **WHEN** a case ends `NOT_FOUND`
- **THEN** the judge is not called for it and it has no verdict

#### Scenario: Judge fail on a passing case
- **WHEN** a case passes every code check and the judge's verdict is fail
- **THEN** the case still counts as passed in the pass rate, and its verdict is fail

#### Scenario: Answer from the judge's own model
- **WHEN** a case's run was served in part by the judge's model, as when the agent fell back to it
- **THEN** the judge is not called and the case's verdict is a judge error naming AG-E6

#### Scenario: Judge throws
- **WHEN** the judge throws for one case
- **THEN** that case's verdict is a judge error naming the exception, and the remaining cases are judged

### Requirement: Each case handed on as it ends
The runner SHALL hand each case's result, with its verdict, to a listener the caller gives as soon as the case ends, before the cost cap is checked.

#### Scenario: Cap crossed after two cases
- **WHEN** the cap stops a run after its second case
- **THEN** the listener has received both cases' results, verdicts included
