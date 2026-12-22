## ADDED Requirements

### Requirement: Variants are compared over three runs each
A free task SHALL compare saved runs and write a committed report. It SHALL take exactly three complete runs of each variant, SHALL call no model, and SHALL refuse runs that lack a question, a run named twice, and runs whose model, acts, effort, judge or, within a variant, other settings differ. A question SHALL count as passed by a variant when it passed in at least 2 of its 3 runs.

#### Scenario: Passed twice
- **WHEN** a question passed in 2 of the 3 runs of `search`
- **THEN** it counts as passed by `search`, and the report shows 2/3

#### Scenario: Two runs only
- **WHEN** a variant has only two runs
- **THEN** the task refuses, names the variant, and the report stays as it was

#### Scenario: Other acts
- **WHEN** one run was made with fewer acts than the others
- **THEN** the task refuses and names the difference

### Requirement: The comparison shows what each variant adds and costs
For each variant the report SHALL show the pass rate on all and on the deciding questions, the passes of each single run, how many answers used the graph, the judge's count, the cost per question without the judge, the median time and the median tokens over all three runs. It SHALL name each question on which the variants differ, or that a variant did not pass every time, with its passes for each variant and the reasons it failed.

#### Scenario: Variants differ
- **WHEN** `one-search` fails a question that the others pass
- **THEN** the report names it with 0/3, 3/3 and 3/3, says that it is a difference, and gives the reason

#### Scenario: Same result everywhere
- **WHEN** every variant passes a question three times
- **THEN** the report does not list it

### Requirement: The rule for the default is applied as fixed
The report SHALL say whether `graph` passed more deciding questions than `search`, which is the rule fixed before the first run. When it did not, the report SHALL say that the owner decides on the default, and no code SHALL change it.

#### Scenario: As many deciding questions
- **WHEN** `graph` and `search` both pass 11 of 11 deciding questions
- **THEN** the report says that the graph is not better and that the owner decides

#### Scenario: More deciding questions
- **WHEN** `graph` passes more deciding questions than `search`
- **THEN** the report says that `graph` stays the default

### Requirement: The README explains the agent and its results
The README SHALL explain the agent with pictures, as those of the other agents do, and SHALL state the threshold, the pass rate, the cost per run and the known failures. The main README, its road picture and the stack table SHALL show agent 4 as built.

#### Scenario: Reader wants the result
- **WHEN** a reader opens the README
- **THEN** it gives each variant's result over three runs, with the acts held, and leads to the report
