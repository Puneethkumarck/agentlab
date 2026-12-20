## ADDED Requirements

### Requirement: The details fit the kind of answer
The model SHALL give each answer one of four kinds in `final_answer`: status, problem, code or explanation. The prompt SHALL say what the details hold for each: for a status what is done, in progress and blocked, with the issues; for a problem what failed, its effect, the next step and the run; for code the file, the setting and the value, then the reason; for an explanation a short one without the names of files, classes, methods or settings. A question that fits several kinds SHALL get the one its main request needs, and explanation when that is unclear. Each answer SHALL still start with the plain part and end with its sources.

#### Scenario: One kind each
- **WHEN** the model gives an answer of any of the four kinds
- **THEN** it is posted with the plain part, the details and the sources

#### Scenario: Unknown or missing kind
- **WHEN** an answer has no kind, or one that is not among the four
- **THEN** the model is told the four once, and the repaired answer is posted

#### Scenario: Not found
- **WHEN** the model names only what is missing
- **THEN** no kind is asked for

#### Scenario: Problem without an effect in the sources
- **WHEN** the sources do not show the effect of a failure or the next step
- **THEN** the prompt asks the answer to say so

### Requirement: The kind comes from the question, not from the person
The prompt SHALL tell the model to choose the kind by what the question asks for, and never to state a guess about who asks or what their job is. What the person asks for SHALL win over the kind: "explain simply" gives no names from the code, and "give me the code details" gives them. No guess about a person SHALL be stored.

#### Scenario: What is stored
- **WHEN** a question is answered
- **THEN** the trace holds the kind of the answer and nothing about the person

## MODIFIED Requirements

### Requirement: Each run is bounded and traced
A run SHALL use `claude-opus-5-5` with at most 10 steps, 120 seconds and 200,000 tokens, each a setting and checked between model calls. It SHALL be one trace that holds its cost, steps, outcome, the paths of its sources and, for an answer, its kind, and no text of the question or the answer.

#### Scenario: Trace of an answer
- **WHEN** a question is answered
- **THEN** one trace holds the run with its cost, steps, sources and the kind of the answer, and the model and tool calls below it

#### Scenario: Trace without an answer
- **WHEN** a run ends without an answer
- **THEN** its trace holds no kind

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, it has one of the four kinds, nothing in it notifies a channel, a group or a person, and its sentences keep to the limit of words. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link, has no known kind or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words
