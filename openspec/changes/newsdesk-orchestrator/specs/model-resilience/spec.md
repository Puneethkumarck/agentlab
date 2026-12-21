## MODIFIED Requirements

### Requirement: A switched run stays on the fallback
Once a run has sent a call to the fallback model, every later call of that run to its primary model SHALL go to the fallback model. A parent run and its child runs SHALL switch together, and a child's first request to the fallback model SHALL carry no thinking block from the primary. Calls to a screening model SHALL still go to that model.

#### Scenario: Next step after the switch
- **WHEN** a run switched to the fallback at step 2 and calls the model at step 3
- **THEN** the step 3 request goes to the fallback model and the primary receives none

#### Scenario: Switch in a child run
- **WHEN** one child run moved to the fallback model
- **THEN** the later calls of its parent and of the other children go to the fallback model
