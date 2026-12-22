## ADDED Requirements

### Requirement: One run at a time holds an ID
While a run is going, its `savedRunId` SHALL be held by it. Another request with that ID and question SHALL be refused with 409 `AGL-REG-0202`, before any model call and also on another instance of the agent, and SHALL change nothing of the run. A run that has ended or stopped SHALL free its ID at once. Requests without an ID, or with different IDs, SHALL never wait for or refuse each other.

#### Scenario: Two at once
- **WHEN** the same ID and question are sent to two instances while the first run is still going
- **THEN** one run answers, the other request gets 409 `AGL-REG-0202`, and the history holds one run

#### Scenario: Stopped run
- **WHEN** a run stopped because no model was available, and the same ID and question are sent right after
- **THEN** the run goes on

#### Scenario: Same question from two people
- **WHEN** the same question is asked twice at once, without IDs or with different ones
- **THEN** both get an answer

### Requirement: An ID frees itself after a crash
The hold SHALL be a lease of the run's timeout and a margin, renewed with each saved step. When it has run out, the same ID and question SHALL go on from the last saved step.

#### Scenario: Process died
- **WHEN** a run ended without freeing its ID and its lease has run out
- **THEN** the same ID and question go on from the last saved step

#### Scenario: Renewed
- **WHEN** a run saves a step
- **THEN** its lease runs for its whole length again

### Requirement: A run that lost its ID saves nothing more
A run whose ID was taken over SHALL save no further step and no outcome. When it comes to save one, it SHALL end with 409 `AGL-REG-0202`.

#### Scenario: Taken over
- **WHEN** the lease of a slow run has run out, another request took its ID over, and the slow run gets its reply
- **THEN** the slow run saves nothing, and the history holds only the steps of the other after the last common one

## MODIFIED Requirements

### Requirement: A stopped run goes on by its ID
A run stopped by a crash, by time or by an unavailable model SHALL go on from its last saved step when the same `savedRunId` and question are sent again and its ID is free, also on another instance of the agent. A model reply that was received SHALL NOT be asked for again, also when it came after the time was up. Lookups that were running MAY be repeated. The run SHALL keep its run ID.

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

### Requirement: A saved run ID that cannot be used is refused
`savedRunId` SHALL hold 1 to 64 letters, digits, hyphens or underscores. A malformed one, and one sent while the variant saves no runs, SHALL be a bad request that says so. One that belongs to another question or other acts SHALL be refused with 409 `AGL-REG-0201`, whether that run is still going or not. All of it comes before any model call. The order of the acts makes no difference.

#### Scenario: Malformed
- **WHEN** `savedRunId` holds a space or 65 characters
- **THEN** the response is 400 `AGL-REG-0003` naming the field

#### Scenario: Variant that saves nothing
- **WHEN** `savedRunId` is sent while the variant is `graph`
- **THEN** the response is 400 `AGL-REG-0003` and says that this variant saves no runs

#### Scenario: Another question
- **WHEN** `savedRunId` is sent with another question than before
- **THEN** the response is 409 `AGL-REG-0201` and the saved run stays as it was
