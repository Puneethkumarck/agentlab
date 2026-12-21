# platform-checkpoints Specification

## Purpose

Lets an unfinished run go on from the stages it finished, instead of paying for them again, and keeps two runs from working on the same request at once.

## Requirements

### Requirement: One run holds a request key
A run SHALL claim its request key before its first model call. The claim SHALL be a lease that lasts the run's timeout plus a margin and is renewed at each checkpoint. While it lasts, another claim of the same key SHALL fail with a typed error, a fresh one included.

#### Scenario: Second claim
- **WHEN** a run holds a key and another run claims it
- **THEN** the second claim fails and the first run's checkpoints are unchanged

#### Scenario: Crashed run
- **WHEN** a run stops without an ending and its lease has run out
- **THEN** the next claim succeeds and gets that run's checkpoints

#### Scenario: Claimed at once
- **WHEN** several runs claim a free key at the same time
- **THEN** exactly one gets it

### Requirement: Only the holder writes
Every write SHALL change nothing unless the writing run still holds the key.

#### Scenario: Lease lost
- **WHEN** a run's lease ran out, another run took the key, and the first run saves, releases or deletes
- **THEN** nothing the second run holds or saved changes

### Requirement: Finished stages are not asked again
A stage's valid output SHALL be saved under its stage and input, and a vote's also under its number, with the model that answered that call, whatever other calls of the run finish meanwhile. In a resumed run the stage SHALL return the saved output without a model call, provided it still passes the stage's rules. A valid reply that arrives after the timeout SHALL be saved although the run ends `TIMEOUT`.

#### Scenario: Resumed stage
- **WHEN** a resumed run reaches a stage whose output was saved for the same input
- **THEN** no model call is made and the workflow gets the saved output

#### Scenario: Other input
- **WHEN** the stage's input differs from the saved one
- **THEN** the model is called

#### Scenario: Three votes on one input
- **WHEN** a run saved the first and second vote on an input and is resumed
- **THEN** only the third is asked

#### Scenario: Switch beside a call in flight
- **WHEN** a reply of the pinned model arrives after another call of the run moved to the fallback model
- **THEN** its checkpoint names the pinned model, and the other call's names the fallback model

### Requirement: When a run resumes
A run SHALL resume only from an earlier run that ended by timeout, model outage or crash and left a checkpoint made by the pinned model. Any other ending SHALL delete the run's checkpoints. A fresh run SHALL discard them once it holds the key.

#### Scenario: Ended otherwise
- **WHEN** a run ends answered, not found, invalid, refused, at a step or token limit, by a guard or by an unexpected failure
- **THEN** its checkpoints are deleted and its key is free

#### Scenario: Made by the fallback model
- **WHEN** the first stage was served by the pinned model and the second by the fallback model
- **THEN** a later run resumes from the first stage only

### Requirement: Tables only where they are used
Flyway SHALL create the tables from SQL in `platform-core`, in a schema and history table of their own, and only for an agent that has a database and switches checkpoints on. An agent's own migrations SHALL still run.

#### Scenario: Agent without a database
- **WHEN** the research assistant starts
- **THEN** it starts without a database, and has no JDBC, jOOQ or Flyway on its classpath

#### Scenario: Agent with its own tables
- **WHEN** the team Slack agent starts
- **THEN** its own migrations run and it has no checkpoint tables

### Requirement: A child run saves for its parent
A child run SHALL find and save stage outputs in its parent's checkpoints, with the parent's usage. A workflow SHALL be able to read a saved output without starting a call or a child run for it; an output that no longer passes the stage's rules SHALL count as not saved.

#### Scenario: Usage beside a child's checkpoint
- **WHEN** a run made one call, and then its child made one and saved its output
- **THEN** the saved usage is two steps and the tokens of both

#### Scenario: Saved output that breaks a rule
- **WHEN** a saved output does not pass its stage's rules
- **THEN** reading it gives nothing and makes no call
