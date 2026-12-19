## MODIFIED Requirements

### Requirement: Business tests replay the recordings
Once recorded, the business tests of the five scenarios SHALL replay their recordings and compare the whole response. A model request that a recording with stage data does not hold SHALL fail its business test. Stop and fault paths SHALL stay scripted. A unit test SHALL fail when a scenario has no recording or a recording identifies the account.

#### Scenario: Ordinary day replayed
- **WHEN** the ordinary recording is replayed
- **THEN** the response holds the recorded stories with their items' links, after one model call

#### Scenario: Refreshed recording
- **WHEN** the owner refreshes a scenario
- **THEN** its recording holds the stage and input beside each reply, and its business test passes without an edit
