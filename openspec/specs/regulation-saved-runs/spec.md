# regulation-saved-runs Specification

## Purpose

How the owner looks back at the runs that the variant `langgraph` has saved, and starts a new run from a step of one, from the command line.

## Requirements

### Requirement: The command lists the saved runs
`savedRuns` with `list` SHALL print one line for each saved run, the newest first: when it began, its ID, its outcome and its question. A run without an outcome SHALL be shown as going or as stopped, and one whose outcome this version cannot read as unreadable. With no saved run it SHALL say so.

#### Scenario: Three runs
- **WHEN** an ended, a stopped and a going run are saved
- **THEN** each has a line with its state, and the one that began last comes first

#### Scenario: Saved before the question was kept
- **WHEN** a run was saved before the table held questions
- **THEN** it is listed, and its line says that the question was not kept

### Requirement: The command shows a run step by step
`savedRuns` with `show <id>` SHALL print the run's question, acts, start, outcome and use, then each saved step in order: what the model asked for or wrote, what each lookup returned, and the tokens of each model call. The answer SHALL come last, with its citations. A reply that came after the time was up SHALL be shown as such, and only once when the run has gone on with it. Steps that this version cannot read SHALL be reported, not end in a stack trace.

#### Scenario: Answered run
- **WHEN** a run that read a provision and answered is shown
- **THEN** the output holds the call with its arguments, the provision's text, the tokens and the cited answer, in the order they happened

#### Scenario: A run that went on
- **WHEN** a run stopped with a late reply and then went on to its answer
- **THEN** the reply is shown once, and the next step says that the run went on with it

#### Scenario: Saved by another version
- **WHEN** the steps or the outcome of a run cannot be read
- **THEN** the output says so and shows the rest

#### Scenario: Unknown ID
- **WHEN** the ID belongs to no saved run
- **THEN** the message says so and names `list`, and the command fails

### Requirement: Saved text cannot disguise itself
The question SHALL stand on one line, and control characters SHALL be left out of all output.

#### Scenario: Question with a heading in it
- **WHEN** a question holds line breaks and control characters
- **THEN** it is shown on one line without them

### Requirement: The command can write to a file
`show <id> --file=<path>` SHALL write the same text to that file and print where. It SHALL NOT overwrite a file.

#### Scenario: File
- **WHEN** a run is shown with `--file`
- **THEN** the file holds what would have been printed

### Requirement: Looking back is free and changes nothing
Listing and showing SHALL need no API key, call no model and change nothing in the database.

#### Scenario: No agent
- **WHEN** no agent is running and no key is set
- **THEN** both uses work, and the saved run is as it was

### Requirement: A saved run keeps its question
A run SHALL be saved with the text of its question and the acts it named, without characters that Postgres cannot hold. A run saved without them SHALL get them when it goes on.

#### Scenario: Character that cannot be held
- **WHEN** a question holds the character NUL
- **THEN** the run is saved without that character and is not refused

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
