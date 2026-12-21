## MODIFIED Requirements

### Requirement: In-scope stories not shown
An answered digest SHALL carry the number of in-scope stories that did not fit and whether that number is approximate. The baseline's SHALL be approximate, since the model counts. The chain's and the route's SHALL be exact, since code counts the grouped stories beyond the first 10. A count above 0 with fewer than 10 stories, or a negative count, SHALL be invalid.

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
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model, or the `group` stage of the chain or the route does, and the run is answered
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

## ADDED Requirements

### Requirement: The route sends each story to its category's writer
The route SHALL call `select` and `group` as the chain does, with the same prompts and checks, and then one writer per story of the first 10, one after the other in the grouping's order. Code SHALL choose the writer by the story's category: `write-regulation`, `write-market`, `write-technology` or `write-business`. A writer SHALL get only its story's items and SHALL return only topics and a summary. Code SHALL take order, citations and category from `group`, so a story's category in the digest is the one it was routed by.

#### Scenario: Mixed categories
- **WHEN** `group` returns a regulation, a business and a second regulation story
- **THEN** the writers called are `write-regulation`, `write-business` and `write-regulation`, each with its own story's items only, and the digest keeps that order and those categories

#### Scenario: Same planning as the chain
- **WHEN** the chain and the route build the same day with the same `select` reply
- **THEN** their `select` and `group` requests are the same

### Requirement: Code checks every stage of the route
`select` and `group` SHALL be checked as in the chain. A written story SHALL be valid only with at least one topic and a summary that is not blank. An invalid reply SHALL get one repair that names the problem.

#### Scenario: Story without a topic
- **WHEN** a writer first returns no topic and then a valid text
- **THEN** the repair names the missing topic, and the run goes on with the second reply
