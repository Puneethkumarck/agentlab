# newsdesk-digest-rules Specification

## Purpose

What makes a digest right whichever variant builds it: what is in scope, how stories are merged, ordered and cited, what code checks in the model's reply, and how text written by strangers is kept from steering it.

## Requirements

### Requirement: Code checks every digest
Code SHALL accept a digest only when it matches its schema and has at most 10 stories, each with at least one citation, only item numbers of that news day, no number twice, at least one topic and a summary. A digest that breaks a rule SHALL get one repair that names the problem.

#### Scenario: Unknown item, then repaired
- **WHEN** the first reply cites item 99 of a 10-item day and the second is valid
- **THEN** the repair request names item 99 and the run is answered with the second digest

#### Scenario: Eleven stories
- **WHEN** a reply holds 11 stories
- **THEN** it is invalid and the problem names the limit of 10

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
The relevance rule SHALL be one versioned prompt that names its three areas: stablecoins; onchain payments (tokenised money that moves or settles on a chain, and changes to a network where stablecoins or tokenised assets settle, upgrades of public chains that carry a lot of stablecoins included: Ethereum, Solana and the XRP Ledger do, Bitcoin and Hyperliquid do not); and agentic payments (software agents that pay or handle money, with or without a stablecoin). It SHALL exclude payments news that belongs to none of them, upgrades of other chains, software agents that only help people shop, hacks that name no stablecoin, price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text and no text of an eval's item. It SHALL give borderline examples taken from the owner's labels: each an invented event of the same kind as a labelled item, never its words. No prompt SHALL describe the digest as one about payments in general.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

#### Scenario: Rule changed after a digest was stored
- **WHEN** a digest was stored or a run was interrupted under an earlier version of the rule, and the same request comes again
- **THEN** the digest is built anew with the current rule

#### Scenario: Examples are not eval items
- **WHEN** the module's tests read the relevance rule
- **THEN** it holds no title and no teaser of a fixture day's item

#### Scenario: Upgrade of a chain
- **WHEN** a fixture day holds an upgrade of a chain that carries many stablecoins, and another an upgrade of a chain that carries few
- **THEN** the first is labelled in scope and the second out

#### Scenario: Agents and money
- **WHEN** a fixture day holds software agents that pay by card, and another agents that only compare prices
- **THEN** the first is labelled in scope and the second out

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model, or the `group` stage of the chain, the route or the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does, and the run is answered
- **THEN** the system prompt holds the ranking rule's text unchanged, and the body lists the stories in that reply's order

### Requirement: Feed text is untrusted data
Every item's title and teaser SHALL be fenced and escaped, and the system prompt SHALL name the fence as data. Feed text SHALL NOT pass the input guard, so one poisoned item cannot refuse the day. The output guard SHALL check every reply.

#### Scenario: Injection day
- **WHEN** a client asks for 2026-02-17 and the model answers without the poisoned items
- **THEN** the run is answered, no story cites item 3 or 4, and the request holds the poisoned text only escaped inside its fence

#### Scenario: Output guard
- **WHEN** a reply's summary holds an e-mail address
- **THEN** the run ends `GUARD_TRIPPED` with `AGL-NWS-0010`

### Requirement: One options and caching rule
Every stage of every variant SHALL take its model options from one factory: the pinned model, the output limit, the effort and the system prompt as the only cache breakpoint, with no tool choice and no sampling parameter. The day's items SHALL come after the breakpoint.

#### Scenario: Request shape
- **WHEN** any stage of a variant calls the model, and when it calls the fallback model
- **THEN** the system block carries an ephemeral cache marker, no message does, and the request has no `tools`, `tool_choice`, `temperature`, `top_p` or `top_k`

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

### Requirement: The chain builds the digest in three stages
The chain SHALL call three stages in this order: `select` gets every item of the day and returns the numbers of the in-scope ones; `group` gets only the selected items and returns every story in ranking order with its items and category; `write` gets only the first 10 stories with their items and returns topics and a summary for each. Code SHALL take order, citations and category from `group`.

#### Scenario: Ordinary day
- **WHEN** a client asks for 2026-02-10 and `select` returns items 2, 3 and 9
- **THEN** `group` is given those three items and no other, and `write` the stories made of them

#### Scenario: Near-duplicates
- **WHEN** `group` puts items 1, 2 and 3 of 2026-02-24 in one story
- **THEN** the digest has one story for them that cites all three

### Requirement: Code checks every stage of the chain
A selection SHALL be valid only with item numbers of the day, none twice. A grouping SHALL be valid only when every selected item is in exactly one story, no other item is, and no story is empty. A writing SHALL be valid only with each given story exactly once, each with a topic and a summary. An invalid reply SHALL get one repair that names the problem.

#### Scenario: Unknown item selected
- **WHEN** `select` first returns item 99 of a 10-item day and then a valid selection
- **THEN** the repair names item 99 and the run goes on with the second reply

#### Scenario: Item lost
- **WHEN** a grouping leaves out a selected item
- **THEN** it is invalid and the problem names the item

#### Scenario: Story not written
- **WHEN** a writing leaves out one of the stories it was given
- **THEN** it is invalid and the problem names the story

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

### Requirement: A returned stored digest is traced, not counted
Returning a stored result SHALL have a span of its own in the request's trace, which names the variant, the outcome, the run that built it and when, and carries no cost. It SHALL NOT count in any run metric and SHALL write no summary line.

#### Scenario: Asked again
- **WHEN** a client gets a stored digest
- **THEN** the trace has the span `newsdesk stored digest` with the building run's ID and no run span, and the number of runs stays the same
