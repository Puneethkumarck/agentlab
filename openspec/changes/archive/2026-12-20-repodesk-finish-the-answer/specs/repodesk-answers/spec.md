## MODIFIED Requirements

### Requirement: Each run is bounded and traced
A run SHALL use `claude-opus-5-5` with at most 16 steps, 120 seconds and 400,000 tokens, each a setting and checked between model calls. It SHALL be one trace that holds its cost, steps, outcome, the paths of its sources and, for an answer, its kind, and no text of the question or the answer.

#### Scenario: Trace of an answer
- **WHEN** a question is answered
- **THEN** one trace holds the run with its cost, steps, sources and the kind of the answer, and the model and tool calls below it

#### Scenario: Trace without an answer
- **WHEN** a run ends without an answer
- **THEN** its trace holds no kind

## ADDED Requirements

### Requirement: Only a finished answer is posted
The prompt SHALL name the most steps a run may take, from the setting, and SHALL ask the model to stop looking things up once the sources hold the whole answer, with the names and values a person needs to act on it. Near a limit the model SHALL be told to finish with the whole answer, or with "not found" that names the missing part, and never to give a part as if it were the whole. A run that reaches a limit all the same SHALL post no text of the model.

#### Scenario: Finished near the limit
- **WHEN** the model looks things up until three steps are left, is told to finish and then answers
- **THEN** that answer is posted

#### Scenario: Steps in the prompt
- **WHEN** a question is sent to the model
- **THEN** the system prompt names the number of steps of the setting

#### Scenario: Limit reached all the same
- **WHEN** the model goes on looking things up in the last step
- **THEN** the thread gets the fixed reply for a limit and nothing else
