# repodesk-recorded-replies Specification

## Purpose

Keeps the team Slack agent's business tests honest without a paid call: they replay what the real models answered to questions about a made-up repository, and a run that did not end as expected is never recorded.

## Requirements

### Requirement: Recording task of the team Slack agent
The agent SHALL have a key-gated `recordModelReplies` task that records with the real models: a code question, a status question, a follow-up in a thread, a question without an answer, a screened question and a screened chat message. It SHALL read only the made-up shop and SHALL reach neither the real Slack nor the real GitHub. Arguments SHALL limit it to the scenarios they name. Neither gate SHALL run it, and the fast gate SHALL compile it.

#### Scenario: No key
- **WHEN** the task is invoked without `ANTHROPIC_API_KEY`
- **THEN** it is skipped with a message

#### Scenario: No key for the screening
- **WHEN** a screened scenario is to be recorded without `TYPESAFE_API_KEY`
- **THEN** the task fails before any model call and names the key

#### Scenario: Both models
- **WHEN** the screened question is recorded
- **THEN** Jev's reply and Claude's replies are written, each with its model ID and the date

#### Scenario: Unknown scenario
- **WHEN** an argument names no scenario
- **THEN** the task fails and lists the scenarios

### Requirement: Only a run that ended as expected is recorded
The recorder SHALL write nothing for a scenario, SHALL keep its earlier recording, SHALL say why and SHALL fail the task, unless the run had the expected outcome, words, source and screening decision, with every reply from the pinned models and no repair. The question without an answer MAY need the one repair, because the model often names the missing part at too great a length first. The other scenarios SHALL still be recorded.

#### Scenario: Wrong outcome
- **WHEN** the question without an answer gets an answer
- **THEN** its earlier files stay, the reason is logged, and the task fails naming the scenario

#### Scenario: Other decision
- **WHEN** Jev offers on the question it should answer
- **THEN** nothing is written and the reason names both decisions

#### Scenario: Repair needed
- **WHEN** the model needed a second final answer for a question that has an answer
- **THEN** nothing is written and the reason says so

### Requirement: Recorded replies are replayed without an edit
Business tests SHALL replay every recorded scenario through the whole agent and SHALL require the outcome the recorder required. A set that lacks a file, or holds one of no scenario, SHALL fail a test; no recording at all SHALL not. A file that identifies an account SHALL fail a test. Stop and fault paths and offers SHALL stay scripted.

#### Scenario: Recordings committed
- **WHEN** the six scenarios are recorded and committed
- **THEN** the business tests replay them without a code change

#### Scenario: Partly recorded
- **WHEN** one of the files is missing
- **THEN** a unit test fails and names it
