## MODIFIED Requirements

### Requirement: Variants are compared over three runs each
A free task SHALL compare saved runs and write a committed report. It SHALL take the variants `one-search`, `search`, `graph` and `langgraph`, and for each of them exactly three complete runs of the first questions and exactly three of the harder ones. It SHALL call no model, and SHALL refuse a run that holds questions of both sets or lacks one of its set, a run named twice, and runs whose model, acts, effort, judge or, within a variant, other settings differ. A question SHALL count as passed by a variant when it passed in at least 2 of the 3 runs that asked it.

#### Scenario: Passed twice
- **WHEN** a question passed in 2 of the 3 runs of `search`
- **THEN** it counts as passed by `search`, and the report shows 2/3

#### Scenario: Two runs only
- **WHEN** a variant has three runs of the first questions and only two of the harder ones
- **THEN** the task refuses, names the variant and the set, and the report stays as it was

#### Scenario: Both sets in one run
- **WHEN** a run holds first and harder questions
- **THEN** the task refuses and names the run

#### Scenario: Run of `langgraph`
- **WHEN** three runs of each set were made with `langgraph`
- **THEN** the task compares it like the other variants

#### Scenario: Other acts
- **WHEN** one run was made with fewer acts than the others
- **THEN** the task refuses and names the difference

### Requirement: The comparison shows what each variant adds and costs
For each variant the report SHALL show the pass rate on all and on the deciding questions, how many answers used the graph, the judge's count, the cost per question without the judge, the median time and the median tokens: over all questions, over the first ones and over the harder ones. For each set it SHALL show the passes of each single run. It SHALL name each question on which the variants differ, or that a variant did not pass every time, with its passes for each variant and the reasons it failed.

#### Scenario: Variants differ
- **WHEN** `one-search` fails a question that the others pass
- **THEN** the report names it with 0/3, 3/3, 3/3 and 3/3, says that it is a difference, and gives the reason

#### Scenario: Same result everywhere
- **WHEN** every variant passes a question three times
- **THEN** the report does not list it

#### Scenario: Harder questions apart
- **WHEN** `search` passes every first question and half of the harder ones
- **THEN** the report shows both results, and not only their sum

### Requirement: Eval runs start fresh
The eval's graded runs and the recording SHALL send no `savedRunId`, so a saved step never makes a run look cheap or fast.

#### Scenario: Asked twice
- **WHEN** the eval asks the same question twice with `langgraph`
- **THEN** each is a run of its own that asks the model for every step

### Requirement: The results table compares variants
A committed table SHALL hold one row for each model and variant that was asked every question of its day in one run: the pass rate for all and for the deciding questions, the judge's count, the number of questions the fallback model answered, the cost per question without the judge, what the run cost in all, the median number of model calls, the median and highest number of tokens, the median time and the day. A second table SHALL hold each question with its result and the reasons it failed. A run that was asked only some questions SHALL write no row; the comparison shows those.

#### Scenario: Low pass rate
- **WHEN** the loop with search passes half of its questions
- **THEN** the row is written and the task succeeds

#### Scenario: Harder questions alone
- **WHEN** a run of `langgraph` was asked only the harder questions
- **THEN** the table does not change

## ADDED Requirements

### Requirement: Going on with a run does not mix the two sets
The eval SHALL refuse to ask further questions in a saved run that holds all of the first questions and none of the harder ones, or the other way round, and SHALL name the set that needs a run of its own.

#### Scenario: Run from before the harder questions
- **WHEN** the eval is told to go on with a complete run over the first questions
- **THEN** it refuses, and no question is asked

### Requirement: The rules of ADR-0004 are applied as fixed
The report SHALL state the result of both rules that ADR-0004 fixed before the first run, and no code SHALL change the default.

- `langgraph` counts as equal to `graph` when, over all questions, it passes at most one fewer and passes every deciding question that `graph` passes.
- On the harder deciding questions alone, `graph` is compared with `search`: more for `graph` supports the default, more for `search` gives the decision back to the owner, and a tie changes nothing.

#### Scenario: One question fewer
- **WHEN** `graph` passes 49 questions and `langgraph` 48, and the one it fails is not deciding
- **THEN** the report says that `langgraph` counts as equal and that the default stays `graph`

#### Scenario: A deciding question lost
- **WHEN** `langgraph` passes as many questions as `graph` but fails a deciding one that `graph` passes
- **THEN** the report says that it does not count as equal and names the question

#### Scenario: As many harder deciding questions
- **WHEN** `graph` and `search` pass the same number of the harder deciding questions
- **THEN** the report says that nothing changes, whatever the first deciding questions show

#### Scenario: Search passes more
- **WHEN** `search` passes more of the harder deciding questions than `graph`
- **THEN** the report says that the owner decides on the default again

### Requirement: The comparison counts the code of the two loops
The report SHALL give the lines of code that only `graph` and only `langgraph` need, counted by one rule: every line of the main code and the migrations that is not blank and not a `package` or `import` line. It SHALL show the loop of `langgraph` apart from the code for saving, resuming, branching and deleting runs, and SHALL say that files both use are left out.

#### Scenario: File renamed
- **WHEN** a counted file no longer exists
- **THEN** a test fails and names it

### Requirement: A check that restored reasoning is accepted
The eval task SHALL offer a check that asks one question with `langgraph`, stops the run at the first request that carries reasoning from an earlier reply, and lets a newly started agent on the same database go on with it by its ID. The check SHALL pass only when the first request after the stop equals the stopped one, reasoning and signatures included, the pinned model answered every call, and the run ended with an answer. It SHALL write no results and grade nothing.

#### Scenario: Reasoning accepted
- **WHEN** the resumed request carries the same reasoning and the model answers
- **THEN** the check passes and says how many reasoning parts were restored and what it cost

#### Scenario: No reasoning to restore
- **WHEN** the model answers the question without any reasoning before its last call
- **THEN** the check fails and says to name another question

#### Scenario: Refused by the provider
- **WHEN** the provider refuses the resumed request
- **THEN** the check fails, also when another model could answer

#### Scenario: No key
- **WHEN** the check is asked for without `ANTHROPIC_API_KEY`
- **THEN** it refuses and starts nothing

## REMOVED Requirements

### Requirement: The rule for the default is applied as fixed
**Reason**: It compared `graph` with `search` over all deciding questions. That question is answered in ADR-0002, and ADR-0004 fixed new rules for the harder ones.
**Migration**: "The rules of ADR-0004 are applied as fixed" takes its place.
