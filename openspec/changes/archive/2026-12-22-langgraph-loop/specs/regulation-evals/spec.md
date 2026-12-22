## MODIFIED Requirements

### Requirement: Each variant has its own path rules
The rules for the path SHALL belong to a variant. For `one-search` the model makes no lookup. For the others there SHALL be a lookup, and only the variant's tools are used: for `search` the first is a search, for `graph` and `langgraph` a search or a term looked up. Reading or following an address that no lookup returned SHALL be allowed after that, since the law's text names provisions.

#### Scenario: Answer from memory
- **WHEN** the model reads an address, or follows its references, before any search or term
- **THEN** the question fails, whatever the answer says

#### Scenario: Term first
- **WHEN** a run of `graph` begins by looking up a term
- **THEN** the path rule is met

#### Scenario: No lookup
- **WHEN** a run of `one-search` answers without a tool call
- **THEN** the path rule is met

### Requirement: Variants are compared over three runs each
A free task SHALL compare saved runs and write a committed report. It SHALL take exactly three complete runs of each of the variants `one-search`, `search` and `graph`, SHALL call no model, and SHALL refuse runs of another variant, runs that lack a question, a run named twice, and runs whose model, acts, effort, judge or, within a variant, other settings differ. A question SHALL count as passed by a variant when it passed in at least 2 of its 3 runs.

#### Scenario: Passed twice
- **WHEN** a question passed in 2 of the 3 runs of `search`
- **THEN** it counts as passed by `search`, and the report shows 2/3

#### Scenario: Two runs only
- **WHEN** a variant has only two runs
- **THEN** the task refuses, names the variant, and the report stays as it was

#### Scenario: Other acts
- **WHEN** one run was made with fewer acts than the others
- **THEN** the task refuses and names the difference

#### Scenario: Run of `langgraph`
- **WHEN** one of the runs was made with `langgraph`
- **THEN** the task refuses, names the variant, and the report stays as it was

### Requirement: The use of the graph is counted
The results table SHALL show for each run how many questions called at least one lookup that only the graph has, since a run that never used it says nothing about it.

#### Scenario: Graph not used
- **WHEN** a run of `graph` answers every question by search
- **THEN** the table shows 0 questions that used the graph

#### Scenario: Same lookups on another engine
- **WHEN** a run of `langgraph` looks up a term
- **THEN** that question counts as one that used the graph
