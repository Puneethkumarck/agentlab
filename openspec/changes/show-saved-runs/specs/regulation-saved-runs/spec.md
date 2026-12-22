## Purpose

How the owner looks back at the runs that the variant `langgraph` has saved, from the command line.

## ADDED Requirements

### Requirement: The command lists the saved runs
`savedRuns` with `list` SHALL print one line for each saved run, the newest first: when it began, its ID, its outcome and its question. A run without an outcome SHALL be shown as going or as stopped. With no saved run it SHALL say so.

#### Scenario: Three runs
- **WHEN** an ended, a stopped and a going run are saved
- **THEN** each has a line with its state, and the one that began last comes first

#### Scenario: Saved before the question was kept
- **WHEN** a run was saved before the table held questions
- **THEN** it is listed, and its line says that the question was not kept

### Requirement: The command shows a run step by step
`savedRuns` with `show <id>` SHALL print the run's question, acts, start, outcome and use, then each saved step in order: what the model asked for or wrote, what each lookup returned, and the tokens of each model call. The answer SHALL come last, with its citations. A reply that came after the time was up SHALL be shown as such. Steps that this version cannot read SHALL be reported, not end in a stack trace.

#### Scenario: Answered run
- **WHEN** a run that read a provision and answered is shown
- **THEN** the output holds the call with its arguments, the provision's text, the tokens and the cited answer, in the order they happened

#### Scenario: Unknown ID
- **WHEN** the ID belongs to no saved run
- **THEN** the message says so and names `list`, and the command fails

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
