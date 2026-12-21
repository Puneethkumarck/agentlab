## MODIFIED Requirements

### Requirement: A switched run stays on the fallback
Once a run has sent a call to the fallback model, every later call of that run to its primary model SHALL go to the fallback model. A parent run and its child runs SHALL switch together. Calls to a screening model SHALL still go to that model.

#### Scenario: Next step after the switch
- **WHEN** a run switched to the fallback at step 2 and calls the model at step 3
- **THEN** the step 3 request goes to the fallback model and the primary receives none

#### Scenario: Switch in a child run
- **WHEN** one child run moved to the fallback model
- **THEN** the later calls of its parent and of the other children go to the fallback model

### Requirement: Thinking dropped on the switch
A call sent to the fallback model SHALL carry no thinking block that the fallback model did not write in that run, whichever of the run's calls the reply belongs to. Thinking blocks of the fallback model's own replies SHALL be sent back to it unchanged. Text, tool calls and tool results SHALL stay as they were.

#### Scenario: Thinking before the switch
- **WHEN** the primary replied with a thinking block and a tool call at step 1 and failed at step 2
- **THEN** the fallback request holds the tool call and its result and no thinking block

#### Scenario: Fallback keeps its own thinking
- **WHEN** a switched run's fallback model replied with a thinking block and a tool call, and the run makes its next call
- **THEN** that call holds the fallback's thinking block and no thinking block from before the switch

#### Scenario: Repair of a call beside the one that switched
- **WHEN** one of two calls in flight gets an invalid reply with a thinking block from the primary, and the other call then moves the run to the fallback model
- **THEN** the repair of the first goes to the fallback model without that thinking block
