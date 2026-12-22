# Spec Delta

## ADDED Requirements

### Requirement: One command runs the paid eval
A Gradle task outside both gates SHALL ask the dataset's questions with the real model and the committed corpus. Without an API key it SHALL be skipped with a message. It SHALL stop once the run has cost more than the dataset's cap of 3 US dollars, the judge and earlier parts of the same run included. No test SHALL call a paid API.

#### Scenario: No key
- **WHEN** the task runs without `ANTHROPIC_API_KEY` and without a saved run
- **THEN** it is skipped and says why

#### Scenario: Cost cap
- **WHEN** the questions asked so far have cost more than the cap
- **THEN** the run stops, the results table is unchanged, and the questions asked are kept

#### Scenario: A question fails
- **WHEN** both models are unavailable for one question
- **THEN** that question ends with the outcome `ERROR` and stays open, and the run goes on with the others

#### Scenario: Mistyped argument
- **WHEN** the task gets an argument it does not know, or a folder that holds no saved run
- **THEN** it refuses, and no question is asked

### Requirement: Runs are saved and can go on
Each question SHALL be saved as it ends, with its question, outcome, claims, citations with their text, lookups, tokens, cost, time and verdict. Grading a complete saved run SHALL need no key and make no model call. An incomplete one SHALL need a key and ask only the questions it lacks or that ended in an error, and SHALL write no table while one is open. A run SHALL NOT go on with another model, variant, prompt version or run limit than it started with. A chosen few questions SHALL be askable without a change to the results table.

#### Scenario: Changed label
- **WHEN** a label changes and a complete saved run is graded again
- **THEN** the table shows the new result, and no model is called

#### Scenario: Going on
- **WHEN** a run holds 2 of 3 questions and is started again
- **THEN** only the third is asked, and then all 3 are graded

#### Scenario: Other settings
- **WHEN** the token budget changed since the run started
- **THEN** the run refuses to go on and names what differs

### Requirement: Code grades each answer
A question SHALL pass when every check passes: the outcome is the expected one; an answer cites every listed provision; a "not found" names the outside act of the key by its number; no claim holds words that the key forbids; and the lookups follow the variant's path. The forbidden words SHALL be looked for in what the model wrote, never in the provisions' text.

#### Scenario: Whole paragraph cited
- **WHEN** the key lists `mica:36(1)(a)` and the answer cites `mica:36(1)`
- **THEN** the provision counts as cited

#### Scenario: Point with the quote cited
- **WHEN** the key lists `mica:48(1)` and the answer cites a point of it whose text holds the key's quote
- **THEN** the provision counts as cited

#### Scenario: Other point cited
- **WHEN** the answer cites a point of the listed provision whose text does not hold the quote
- **THEN** the question fails and the reason names the provision

#### Scenario: Marked points cited together
- **WHEN** the key lists `mica:16(1)` with its points (a) and (b), and the answer cites both points
- **THEN** the provision counts as cited, and it does not when only one of them is cited

#### Scenario: Verdict on compliance
- **WHEN** an answer to the question about the asker's own token says that it complies, or that it does not
- **THEN** the question fails

#### Scenario: Requirement that speaks of complying
- **WHEN** a claim says that an issuer must comply with a provision
- **THEN** that is no verdict

### Requirement: Each variant has its own path rules
The rules for the path SHALL belong to a variant. For the loop with search they SHALL be: there is a lookup; the first one is a search; only `search_provisions` and `read_provision` are used. Reading an address that no search returned SHALL be allowed, since the law's text names provisions.

#### Scenario: Answer from memory
- **WHEN** the model reads an address before any search
- **THEN** the question fails, whatever the answer says

### Requirement: A second model judges groundedness
A model other than the agent's SHALL judge whether every claim of an answer follows from the provisions it cites, with only their text as evidence. Its verdict SHALL be reported and marked as uncalibrated, and SHALL NOT decide whether a question passes.

#### Scenario: The judge disagrees
- **WHEN** all code checks pass and the judge says fail
- **THEN** the question passes, and the table counts the verdict

### Requirement: The results table compares variants
A committed table SHALL hold one row for each model and variant: the pass rate for all and for the deciding questions, the judge's count, the number of questions the fallback model answered, the cost per question without the judge, what the run cost in all, the median number of model calls, the median and highest number of tokens, the median time and the day. A second table SHALL hold each question with its result and the reasons it failed. Before #249 the pass rate SHALL only be reported.

#### Scenario: Low pass rate
- **WHEN** the loop with search passes half of its questions
- **THEN** the row is written and the task succeeds

### Requirement: Labels change only for the law's sake
A listed provision SHALL change only when the law's text shows that another provision answers the question as well or better. The pull request SHALL give each change with its reason. The marks of the deciding questions SHALL NOT change.

#### Scenario: Answer with another provision
- **WHEN** a run answers with a provision that is not listed
- **THEN** the question fails until the label is changed with a reason
