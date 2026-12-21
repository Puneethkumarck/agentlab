## MODIFIED Requirements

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
