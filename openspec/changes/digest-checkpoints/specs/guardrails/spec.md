## MODIFIED Requirements

### Requirement: Output guard after the model
After every model reply and before any tool in it runs, the output guard SHALL check the reply's text and the arguments of its goal-tool call for PII, secrets and injection markers. A refusal SHALL end the run with `GUARD_TRIPPED`; no tool of that reply runs and no answer is returned (AG-G3). A workflow stage's reply that arrives after the timeout SHALL be checked too, before it is saved; a refused one is not saved, and the run keeps its outcome `TIMEOUT`, since the first stop counts.

#### Scenario: Answer leaking an email address
- **WHEN** the model's `final_answer` text contains an email address
- **THEN** the run ends `GUARD_TRIPPED` with no report and no further model call

#### Scenario: Late reply with personal data
- **WHEN** a stage's reply arrives after the timeout and carries an email address
- **THEN** the refusal is audited, the reply is not saved and the run ends `TIMEOUT`
