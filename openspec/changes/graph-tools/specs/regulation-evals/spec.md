# Spec Delta

## ADDED Requirements

### Requirement: The eval asks one variant
The eval SHALL ask with the variant given as `--variant`, or else with the default. A saved run SHALL be graded by the path rules of the variant it was made with. Going on with a run SHALL keep its variant and refuse another one.

#### Scenario: Older run graded again
- **WHEN** a complete run of `search` is graded again while `graph` is the default
- **THEN** its row is that of `search`, by the rules of `search`

#### Scenario: Unknown variant
- **WHEN** the eval gets a variant that does not exist
- **THEN** it refuses, and no question is asked

### Requirement: The use of the graph is counted
The results table SHALL show for each run how many questions called at least one lookup that only the graph has, since a run that never used it says nothing about it.

#### Scenario: Graph not used
- **WHEN** a run of `graph` answers every question by search
- **THEN** the table shows 0 questions that used the graph

### Requirement: The default variant must pass 80%
The eval SHALL fail when `graph` passes less than 80% of its questions, after it has written the results. Other variants SHALL only be reported.

#### Scenario: Default below the threshold
- **WHEN** the loop with the graph passes 18 of 24 questions
- **THEN** the row is written and the task fails

## MODIFIED Requirements

### Requirement: Each variant has its own path rules
The rules for the path SHALL belong to a variant. There SHALL be a lookup, and only the variant's tools are used. For `search` the first lookup is a search. For `graph` it is a search or a term looked up. Reading or following an address that no lookup returned SHALL be allowed after that, since the law's text names provisions.

#### Scenario: Answer from memory
- **WHEN** the model reads an address, or follows its references, before any search or term
- **THEN** the question fails, whatever the answer says

#### Scenario: Term first
- **WHEN** a run of `graph` begins by looking up a term
- **THEN** the path rule is met

### Requirement: The results table compares variants
A committed table SHALL hold one row for each model and variant: the pass rate for all and for the deciding questions, the judge's count, the number of questions the fallback model answered, the cost per question without the judge, what the run cost in all, the median number of model calls, the median and highest number of tokens, the median time and the day. A second table SHALL hold each question with its result and the reasons it failed.

#### Scenario: Low pass rate
- **WHEN** the loop with search passes half of its questions
- **THEN** the row is written and the task succeeds
