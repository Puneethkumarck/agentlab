# platform-final-answer Specification

## Purpose

Gives every tool-loop agent one way to end a run with a typed answer: a `final_answer` tool, a check by the agent's own rules, one repair, and a reminder when a reply ends without the tool.

## Requirements

### Requirement: An agent supplies its answer type and its rules
The platform SHALL provide a `final_answer` tool that takes the agent's arguments type and description, and an answer per run that takes the agent's answer type and a validator returning the problems found. The validator SHALL be given per run, so that it can use what the run has read. No platform type SHALL name an agent's answer, sources or error codes.

#### Scenario: Valid answer
- **WHEN** the model calls `final_answer` alone with an answer the validator accepts
- **THEN** the run holds that answer, and the model is not called again

#### Scenario: Answer type of another agent
- **WHEN** an answer type other than agent 1's, with a validator over what the run has read, is plugged in
- **THEN** recording, repair and reminder work without a platform change

### Requirement: One repair per run
When a recorded answer has problems, or the `final_answer` arguments could not be read, the platform SHALL replace that tool's result with the agent's error (its code, the problems, its fix text), forget the answer and let the loop go on. Results of other tools called in the same turn SHALL be kept. A run SHALL get one repair, shared with the reminder; a later answer passes through unchanged, and the agent decides what an answer that still has problems means.

#### Scenario: Repaired answer
- **WHEN** the first answer has a problem and the second has none
- **THEN** the model's second request carries the agent's error naming the problem, and the run holds the second answer

#### Scenario: Invalid twice
- **WHEN** both answers have a problem
- **THEN** the model is called twice, and the run holds the second answer with its problems

#### Scenario: Invalid answer beside another tool call
- **WHEN** one turn calls another tool and an invalid `final_answer`
- **THEN** the other tool's result is kept, the `final_answer` result is the error, and the loop goes on

#### Scenario: Unreadable arguments
- **WHEN** the `final_answer` arguments cannot be read as the arguments type
- **THEN** an answer held from an earlier turn is forgotten, the error says so, and the model may answer again

#### Scenario: Unreadable arguments after the repair is spent
- **WHEN** the repair is spent and one turn calls another tool and `final_answer` with arguments that cannot be read
- **THEN** the `final_answer` result is the agent's own tool error, with its code and a fix

### Requirement: One reminder when a reply ends without an answer
When a reply has no tool call, the run has no answer and has not stopped, and its repair is unspent, the platform SHALL send the conversation again with the reply and the agent's reminder added. An empty reply SHALL NOT be sent back. The rule SHALL serve both the framework's tool loop, as an advisor, and a loop an agent writes itself.

#### Scenario: Reply without a tool call
- **WHEN** the model answers in plain text and then calls `final_answer`
- **THEN** the second request ends with the reply and the reminder, and the run holds the answer

#### Scenario: Stopped run
- **WHEN** a run has stopped by a limit, a guard or a refusal
- **THEN** no reminder is sent
