## ADDED Requirements

### Requirement: The orchestrator plans and one worker writes each story
The orchestrator-workers variant SHALL call one stage, `plan`, with every item of the day, the relevance rule and the ranking rule; it returns every story in ranking order with its items and category. Code SHALL then start one worker for each of the first 10 stories. A worker SHALL be a child run that calls the stage `write-story` with its story's items only and returns only topics and a summary. Code SHALL take order, citations and category from `plan`.

#### Scenario: Ordinary day
- **WHEN** `plan` returns a story of items 3 and 9 and one of item 2
- **THEN** two workers are called, one with items 3 and 9 and one with item 2, and the digest holds both in that order whichever ended first

#### Scenario: More than ten
- **WHEN** `plan` returns 12 stories of a 14-item day
- **THEN** ten workers are called

### Requirement: Code checks the plan and every worker
A plan SHALL be valid only with item numbers of the day, none twice, and no empty story; an item in no story is out of scope. A written story SHALL be valid only with at least one topic and a summary that is not blank. An invalid reply SHALL get one repair that names the problem.

#### Scenario: Item in two stories
- **WHEN** `plan` first puts item 3 in two stories and then in one
- **THEN** the repair names item 3 and the run goes on with the second reply

#### Scenario: Items left out
- **WHEN** `plan` returns stories with four of ten items
- **THEN** the plan is valid

#### Scenario: Story without a topic
- **WHEN** a worker first returns no topic and then a valid text
- **THEN** the repair names the missing topic and the story is in the digest

### Requirement: A failed worker ends the run
The first worker that fails SHALL end the run with that worker's outcome. No further worker SHALL start, and the run SHALL end only after those in flight have finished. A worker still invalid after its repair SHALL end the run `INVALID_ANSWER` at stage `write-story`. Each worker SHALL have an equal share of the run's remaining tokens among the workers still to run.

#### Scenario: Refused
- **WHEN** the first of three workers, called one at a time, is refused
- **THEN** the run ends `MODEL_REFUSED` and the other two are not called

#### Scenario: Share used up
- **WHEN** one worker's reply passes its share of the tokens
- **THEN** the run ends `BUDGET_EXHAUSTED`

#### Scenario: Unused share
- **WHEN** the first worker uses less than its share
- **THEN** the next one may use more than the first could

#### Scenario: Outage after the first failure
- **WHEN** one worker is refused and another, already in flight, then finds both models down
- **THEN** the run ends `MODEL_REFUSED` and its checkpoints are deleted

## MODIFIED Requirements

### Requirement: In-scope stories not shown
An answered digest SHALL carry the number of in-scope stories that did not fit and whether that number is approximate. The baseline's SHALL be approximate, since the model counts. Every other variant's SHALL be exact, since code counts the grouped or planned stories beyond the first 10. A count above 0 with fewer than 10 stories, or a negative count, SHALL be invalid.

#### Scenario: Busy day
- **WHEN** a client asks for the baseline digest of 2026-02-20, which has 12 in-scope stories, and the model returns 10 stories and a count of 2
- **THEN** the body shows 10 stories, 2 not shown, marked approximate

#### Scenario: Count with room left
- **WHEN** a reply holds 4 stories and a count of 3
- **THEN** it is invalid and gets its repair

#### Scenario: Counted by code
- **WHEN** the chain groups 12 stories
- **THEN** the body shows the first 10 in the grouping's order and 2 not shown, marked exact, and the writer is given 10 stories

#### Scenario: Counted by code in the route
- **WHEN** the route groups 12 stories of several categories
- **THEN** the body shows the first 10 in the grouping's order and 2 not shown, marked exact, after 10 writer calls

#### Scenario: Counted by code after the plan
- **WHEN** `plan` returns 12 stories
- **THEN** the body shows the first 10 in the plan's order and 2 not shown, marked exact

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its four areas (stablecoins, the movement of money, agentic payments, onchain payments) and excludes price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, or the `plan` stage, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model, or the `group` stage of the chain, the route or the parallel variant, or the `plan` stage, does, and the run is answered
- **THEN** the system prompt holds the ranking rule's text unchanged, and the body lists the stories in that reply's order

### Requirement: Runs are traced by variant and stage
Each run SHALL be one trace whose run span carries the variant, the outcome, the tokens, the cost and the prompt versions, with each chat span naming its stage, its tokens and its cost.

#### Scenario: Answered run
- **WHEN** a baseline run is answered
- **THEN** its run span names `baseline` and the cost, and its chat span names the stage `digest` and the call's tokens and cost

#### Scenario: Chain run
- **WHEN** a chain run is answered
- **THEN** its trace has one chat span each for `select`, `group` and `write`, with their tokens and cost

#### Scenario: Route run
- **WHEN** a route run is answered
- **THEN** its trace has a chat span for `select`, one for `group` and one per story naming its category's writer

#### Scenario: Parallel run
- **WHEN** a parallel run is answered
- **THEN** every vote has a chat span of stage `vote` in the run's trace

#### Scenario: Orchestrator run
- **WHEN** an orchestrator-workers run of three stories is answered
- **THEN** its trace has a chat span of stage `plan` under the run span, and three child run spans, each with a chat span of stage `write-story`

### Requirement: Calls made at the same time are capped
The votes and workers of all runs together SHALL never have more model calls in flight than `newsdesk.calls.max-concurrent`. When a call fails, no further one SHALL start, and the run SHALL end only after those in flight have finished.

#### Scenario: Cap
- **WHEN** a run makes 30 votes under a cap of 4
- **THEN** 4 calls are in flight at the peak, never 5

#### Scenario: Outage during the votes
- **WHEN** both models are down for one vote
- **THEN** the votes in flight are saved, the queued ones are not asked, and the request gets the 503

#### Scenario: Outage at a worker
- **WHEN** both models are down for the first of ten workers
- **THEN** the workers in flight are saved, the queued ones are not asked, and the request gets the 503
