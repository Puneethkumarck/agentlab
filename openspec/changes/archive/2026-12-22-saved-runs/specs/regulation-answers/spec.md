## ADDED Requirements

### Requirement: Each step of a langgraph run is saved
With the variant `langgraph`, a run SHALL be saved in Postgres after each step, under the `savedRunId` of the request or else under its run ID. The library's tables SHALL come from the agent's migration, in the agent's schema, and the library SHALL create none. The other variants SHALL save nothing.

#### Scenario: No ID sent
- **WHEN** a question is asked without `savedRunId`
- **THEN** the answer is as before, and the run is saved under its run ID, which then works as its `savedRunId`

#### Scenario: Refused by the guard
- **WHEN** the guard stops a question
- **THEN** nothing of it is saved

### Requirement: A stopped run goes on by its ID
A run stopped by a crash, by time or by an unavailable model SHALL go on from its last saved step when the same `savedRunId` and question are sent again, also on another instance of the agent. A model reply that was received SHALL NOT be asked for again, also when it came after the time was up. Lookups that were running MAY be repeated. The run SHALL keep its run ID.

#### Scenario: Model unavailable
- **WHEN** both models fail after a lookup, and the same ID and question are sent to a freshly started agent
- **THEN** the model gets only the request that had failed, with the earlier messages and their reasoning unchanged

#### Scenario: Crash during a lookup
- **WHEN** a run ends without notice while a lookup runs, and the same ID and question are sent
- **THEN** the lookup is repeated and the model call before it is not

#### Scenario: Reply after the time was up
- **WHEN** a run stops with `TIMEOUT` because a reply came late, and the same ID and question are sent
- **THEN** that reply is used without a request to the model

#### Scenario: Reminded to give an answer
- **WHEN** a reply without a lookup has been answered with the reminder and the next model call fails
- **THEN** the resumed run sends the reply and the reminder, and does not ask for that reply again

### Requirement: A resumed run knows what it knew
A resumed run SHALL accept citations and outside acts by what the run was given before it stopped. It SHALL carry over its steps, tokens, last lookups, used-up repair and choice of model, and SHALL get fresh time.

#### Scenario: Cites what it read before
- **WHEN** a run read a provision, stopped, and cites it after going on
- **THEN** the answer is valid and cites it

#### Scenario: Names an outside act it saw before
- **WHEN** a run was shown an outside act, stopped, and names it after going on
- **THEN** the outcome is `NOT_FOUND` with that act

#### Scenario: Steps carried over
- **WHEN** a run with a limit of two steps stopped after one and goes on with another lookup
- **THEN** it ends with `STEP_LIMIT` after one more model call

### Requirement: A run that has ended gives its saved outcome
The same `savedRunId` and question of a run that has ended SHALL give the saved outcome, run ID included, without a model call and whatever model, prompt or corpus is in use now. A run has ended unless its time was up, it broke off, or no model was available.

#### Scenario: Reply lost
- **WHEN** a run has answered and the same ID and question are sent again
- **THEN** the response is equal to the first and the model gets no request

#### Scenario: Act no longer held
- **WHEN** a run about an act has ended, the act leaves the corpus, and the same ID and question are sent again
- **THEN** the response is equal to the first

### Requirement: Versions never mix in one answer
An unfinished run saved with another model, the fallback model included, another prompt version, corpus or format of the saved state SHALL start anew under the same ID, and its saved steps SHALL be deleted.

#### Scenario: Prompt changed
- **WHEN** a run stopped, the agent starts with another version of the prompt, and the same ID and question are sent
- **THEN** the run starts from the question, with new usage, and its old steps are gone

#### Scenario: Steps that can no longer be read
- **WHEN** the versions differ and the saved steps cannot be read any more
- **THEN** the run starts anew all the same

### Requirement: A saved run ID that cannot be used is refused
`savedRunId` SHALL hold 1 to 64 letters, digits, hyphens or underscores. A malformed one, one sent while the variant saves no runs, and one that belongs to another question or other acts SHALL be a bad request that says so, before any model call. The order of the acts makes no difference.

#### Scenario: Malformed
- **WHEN** `savedRunId` holds a space or 65 characters
- **THEN** the response is 400 `AGL-REG-0003` naming the field

#### Scenario: Variant that saves nothing
- **WHEN** `savedRunId` is sent while the variant is `graph`
- **THEN** the response is 400 `AGL-REG-0003` and says that this variant saves no runs

#### Scenario: Another question
- **WHEN** `savedRunId` is sent with another question than before
- **THEN** the response is 400 `AGL-REG-0003` and the saved run stays as it was
