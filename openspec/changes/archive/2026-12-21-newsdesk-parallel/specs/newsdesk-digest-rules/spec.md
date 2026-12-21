## MODIFIED Requirements

### Requirement: In-scope stories not shown
An answered digest SHALL carry the number of in-scope stories that did not fit and whether that number is approximate. The baseline's SHALL be approximate, since the model counts. The chain's, the route's and the parallel variant's SHALL be exact, since code counts the grouped stories beyond the first 10. A count above 0 with fewer than 10 stories, or a negative count, SHALL be invalid.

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

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its four areas (stablecoins, the movement of money, agentic payments, onchain payments) and excludes price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model, or the `group` stage of the chain, the route or the parallel variant does, and the run is answered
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

## ADDED Requirements

### Requirement: The parallel variant selects by votes
The parallel variant SHALL ask three votes on every item of the day, each with the relevance rule and that item only. An item SHALL be in scope when at least two of its three votes say so. The items in scope SHALL go through the chain's `group` and `write`, with the same prompts and checks. Votes SHALL be steps of the run, not child runs.

#### Scenario: Two of three
- **WHEN** an item gets two votes for and one against, and another one for and two against
- **THEN** `group` is given the first item and not the second

#### Scenario: Same later stages as the chain
- **WHEN** the votes pick the items the chain's `select` returned for the same day
- **THEN** the `group` request is the same as the chain's

### Requirement: Failed votes count as no, up to a limit
A vote that is refused, or still invalid after its repair, SHALL count as no. Once all votes are in, a run in which more than one vote in ten failed SHALL end `INVALID_ANSWER` naming the stage `vote`. A run that stopped meanwhile SHALL keep its own outcome.

#### Scenario: One failed vote of twelve
- **WHEN** one vote on a day of four items is refused
- **THEN** the run goes on, and the vote counts as no

#### Scenario: Too many failed
- **WHEN** two of twelve votes fail
- **THEN** the run ends `INVALID_ANSWER` at stage `vote`, and `group` is not called

### Requirement: Calls made at the same time are capped
The votes of all runs together SHALL never have more model calls in flight than `newsdesk.calls.max-concurrent`. When a call fails, no further one SHALL start, and the run SHALL end only after those in flight have finished.

#### Scenario: Cap
- **WHEN** a run makes 30 votes under a cap of 4
- **THEN** 4 calls are in flight at the peak, never 5

#### Scenario: Outage during the votes
- **WHEN** both models are down for one vote
- **THEN** the votes in flight are saved, the queued ones are not asked, and the request gets the 503
