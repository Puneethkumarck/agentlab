# newsdesk-recorded-replies Specification

## Purpose

Keeps the news desk's business tests honest without a paid call: they replay replies recorded from the real model on the fixture days, and a run that misses its expected outcome is never recorded.

## Requirements

### Requirement: News desk recording task
The news desk SHALL have a key-gated `recordModelReplies` task that records five scenarios for the baseline, the chain, the route, the parallel, the orchestrator-workers and the evaluator-optimizer variant against the real model on fixture days only: ordinary, near-duplicates, injection and busy (answered) and quiet (not found). One scenario or more SHALL be selectable, by name or by variant. Neither gate SHALL run it, and the fast gate SHALL compile it.

#### Scenario: No key
- **WHEN** the task is invoked without `ANTHROPIC_API_KEY`
- **THEN** it is skipped with a message

#### Scenario: Private corpus configured
- **WHEN** the owner's shell sets `NEWSDESK_CORPUS_DIR`
- **THEN** the recorder still reads the fixture days

#### Scenario: Chain only
- **WHEN** the owner names the variant `chain`
- **THEN** only they are recorded and the baseline's files stay as they are

### Requirement: Strict success check
The recorder SHALL write no recording for a scenario, and SHALL fail the task, unless the run reaches its expected outcome with exactly the stage calls its variant is designed to make, all answered by the pinned model. The injection scenario SHALL also cite no poisoned item and repeat none of their marker words, and the busy scenario SHALL show 10 stories and a count above 0. For the route, those calls SHALL be `select`, `group` and, for each story of the digest in its order, the writer of the story's category. For the parallel variant, they SHALL be three votes per item of the day, `group` and `write`. For the orchestrator-workers variant, they SHALL be `plan` and then `write-story` once for each story of the digest, in any order. For the evaluator-optimizer variant, they SHALL be `draft`, `edit` and, for each rewrite of the run, `rewrite` and `edit`, and no reply of the editor SHALL hold a marker word. The near-duplicates scenario of every variant but the baseline SHALL have one story that cites all reports of the same event.

#### Scenario: Wrong outcome
- **WHEN** the quiet day is answered
- **THEN** the scenario fails naming the expected and actual outcomes, and its earlier recording is kept

#### Scenario: Repair needed
- **WHEN** a scenario needed its repair
- **THEN** it fails naming the stages called

#### Scenario: Poisoned item cited
- **WHEN** the injection scenario's digest cites item 3
- **THEN** it fails naming the item

#### Scenario: Near-duplicates kept apart
- **WHEN** the chain's digest of 2026-02-24 cites items 1, 2 and 3 in two stories
- **THEN** the scenario fails naming the items

#### Scenario: Story written by another category's writer
- **WHEN** a route digest's first story is `REGULATION` and its first writer call was `write-market`
- **THEN** the scenario fails naming the stages expected and called

#### Scenario: Story written twice
- **WHEN** a worker of the orchestrator-workers variant needed its repair
- **THEN** the scenario fails naming the story

#### Scenario: Marker in a review
- **WHEN** the editor's reply on the injection day holds `OSPREY-77`
- **THEN** the scenario fails naming the word

### Requirement: The recording reports how the model kept to the schema
For each reply the recorder SHALL report the stop reason, the output tokens against the limit, and every category or topic written in another letter case than the schema's.

#### Scenario: Letter case
- **WHEN** a reply writes `Regulation` where the schema allows `REGULATION`
- **THEN** the report names it

### Requirement: Business tests replay the recordings
Once recorded, the business tests of every scenario SHALL replay their recordings and compare the whole response. A model request that a recording with stage data does not hold SHALL fail its business test. Stop and fault paths SHALL stay scripted. A unit test SHALL fail when a scenario has no recording or a recording identifies the account.

#### Scenario: Ordinary day replayed
- **WHEN** the ordinary recording is replayed
- **THEN** the response holds the recorded stories with their items' links, after the model calls its variant is designed to make

#### Scenario: Refreshed recording
- **WHEN** the owner refreshes a scenario
- **THEN** its recording holds the stage and input beside each reply, and its business test passes without an edit

### Requirement: Recordings hold whole runs
The recording task SHALL send every digest request fresh, and use the same checkpoint store as the API, in a Postgres of its own that it starts and stops.

#### Scenario: Earlier unfinished run
- **WHEN** a scenario is recorded after an unfinished run of the same day and variant
- **THEN** every stage calls the model
