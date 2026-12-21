## ADDED Requirements

### Requirement: The writer rewrites until the editor passes a draft
The evaluator-optimizer variant SHALL call `draft` with every item of the day, the relevance rule and the ranking rule, which returns a whole digest, and then `edit`, which gets the items and the draft and returns a score from 1 to 10 against its rubric and the changes it wants. A score at or above the configured pass mark SHALL end the run answered with that draft. Otherwise `rewrite` SHALL get the items, that draft and the changes, and `edit` the new draft, at most twice. When no draft passed, the run SHALL be answered with the best-scoring draft, the latest one on a tie. A rewrite with no story SHALL NOT be scored and SHALL end the loop in the same way.

#### Scenario: Passed at once
- **WHEN** the first draft gets the pass mark
- **THEN** the run is answered with it after two model calls

#### Scenario: Passed after a rewrite
- **WHEN** the first draft gets 5 and the second 9 under a pass mark of 8
- **THEN** the run is answered with the second after four calls, and the `rewrite` request holds the first draft and its changes

#### Scenario: Never passed
- **WHEN** three drafts get 6, 7 and 7 under a pass mark of 8
- **THEN** the run is answered with the third after six calls

#### Scenario: Rewrite without a story
- **WHEN** the first draft gets 3 and the rewrite has no story
- **THEN** the run is answered with the first draft, and its verdict is not passed, 3 and one rewrite

#### Scenario: First draft was the best
- **WHEN** three drafts get 7, 4 and 5
- **THEN** the run is answered with the first

### Requirement: Code checks every draft and every review
Code SHALL check every draft by the rules of a digest before the editor sees it. A review SHALL be valid only with a score from 1 to 10, no blank change and, below 10, at least one change. An invalid reply SHALL get one repair that names the problem.

#### Scenario: Invalid draft
- **WHEN** a draft cites an item the day does not have, twice
- **THEN** the run ends `INVALID_ANSWER` at stage `draft` and the editor is not called

#### Scenario: Score without a reason
- **WHEN** a review gives 4 and no change, and then a valid one
- **THEN** the repair names the missing change and the run goes on

### Requirement: The editor's verdict is in the trace
The run span of an answered evaluator-optimizer run SHALL say whether the editor passed the returned draft, its score and how many rewrites there were.

#### Scenario: Not passed
- **WHEN** no draft passed and the best score was 7
- **THEN** the run span says that the editor did not pass it, the score 7 and 2 rewrites

### Requirement: Text for the editor and back is data
The draft and the editor's changes SHALL be fenced and escaped in every request, like feed items, and text from an item or a draft SHALL NOT be taken for a placeholder of the prompt.

#### Scenario: Item aimed at the editor
- **WHEN** `edit` is called for 2026-02-17
- **THEN** the item addressed to the editor is only in its fence, and the system prompt names the fence as data

## MODIFIED Requirements

### Requirement: In-scope stories not shown
An answered digest SHALL carry the number of in-scope stories that did not fit and whether that number is approximate. The baseline's and the evaluator-optimizer's SHALL be approximate, since the model counts. Every other variant's SHALL be exact, since code counts the grouped or planned stories beyond the first 10. A count above 0 with fewer than 10 stories, or a negative count, SHALL be invalid.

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

#### Scenario: Counted by the writer
- **WHEN** the returned draft of the evaluator-optimizer has 10 stories and a count of 2
- **THEN** the body shows 2 not shown, marked approximate

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its four areas (stablecoins, the movement of money, agentic payments, onchain payments) and excludes price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model, or the `group` stage of the chain, the route or the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does, and the run is answered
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

#### Scenario: Evaluator-optimizer run
- **WHEN** a run is answered after one rewrite
- **THEN** its trace has chat spans of the stages `draft`, `edit`, `rewrite` and `edit`
