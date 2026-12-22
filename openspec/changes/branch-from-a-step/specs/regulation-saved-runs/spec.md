## ADDED Requirements

### Requirement: A branch goes on from a step of a saved run
`savedRuns` with `branch <id> <step>` SHALL start a new run from the state after that step, counted as `show` counts, and SHALL end like any run: with an answer or an outcome, within the same limits and checks. The steps and tokens the original had used up to there SHALL count; the time SHALL start anew. The result SHALL be printed as `show` prints a run.

#### Scenario: As it was
- **WHEN** the owner branches from the lookup of a run that has ended
- **THEN** the model is asked with the messages of the original up to that lookup, and the new run ends with what it answers now

#### Scenario: Limit
- **WHEN** a branch starts one step below the step limit and the model asks for another lookup
- **THEN** it ends as `STEP_LIMIT`

### Requirement: A lookup result can be changed for the branch
With `--result=<file>` on a lookup step, the branch SHALL give the model the text of the file in place of what that lookup returned. When the step held several lookups, `--call=<number>` SHALL say which, and the others SHALL run as they are. The replaced lookup SHALL give the branch no provision, so a citation of it SHALL be refused unless the branch reads the provision itself. The output SHALL mark the changed result.

#### Scenario: Citing what was replaced
- **WHEN** the branch cites the provision whose text was replaced
- **THEN** the model is told that the run did not give it that provision in full

#### Scenario: A changed text that is too long
- **WHEN** the changed text is longer than a lookup may give
- **THEN** the branch is refused before any model call

#### Scenario: Branching from a branch with a changed result
- **WHEN** a branch starts from a step of a branch whose result was changed
- **THEN** its output says that it rests on a changed result

#### Scenario: Reading the real provision
- **WHEN** the branch then reads the provision whose text was replaced
- **THEN** the run goes on, and may cite it

#### Scenario: Two lookups, one changed
- **WHEN** one of two lookups of a step is replaced and the branch cites the provision that the other returned
- **THEN** the citation is accepted

### Requirement: A branch is a run of its own
A branch SHALL be saved under a new ID, with the run and the step it came from. The original SHALL stay unchanged. A branch SHALL be refused, with the reason and before any model call, when the step does not exist or has ended the run, when the run is unknown, still going or was saved without its question, when the models, the prompt or the corpus have changed since, or when `--result` names no lookup.

#### Scenario: Original
- **WHEN** a branch has ended
- **THEN** the original's row and steps are as they were

### Requirement: Branching needs a key and says that it costs
The command SHALL say that branching calls the paid model before it does. Without `ANTHROPIC_API_KEY` it SHALL refuse, start no agent and save nothing.

#### Scenario: No key
- **WHEN** no key is set
- **THEN** the command fails with a message, no request is sent and no run is saved
