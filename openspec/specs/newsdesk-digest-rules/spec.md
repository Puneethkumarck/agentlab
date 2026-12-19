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
An answered digest SHALL carry the number of in-scope stories that did not fit and whether that number is approximate. The baseline's SHALL be approximate, since the model counts. A count above 0 with fewer than 10 stories, or a negative count, SHALL be invalid.

#### Scenario: Busy day
- **WHEN** a client asks for 2026-02-20, which has 12 in-scope stories, and the model returns 10 stories and a count of 2
- **THEN** the body shows 10 stories, 2 not shown, marked approximate

#### Scenario: Count with room left
- **WHEN** a reply holds 4 stories and a count of 3
- **THEN** it is invalid and gets its repair

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its four areas (stablecoins, the movement of money, agentic payments, onchain payments) and excludes price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text.

#### Scenario: In the request
- **WHEN** the baseline calls the model
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

### Requirement: Ranking rule shared by every variant
The ranking rule SHALL be one versioned prompt that orders stories: decisions that change what firms may do, then launches and deals that move real money or reach many users, then stories several publishers cover, then the rest. The digest SHALL keep the order the model gave.

#### Scenario: In the request and the body
- **WHEN** the baseline calls the model and gets a valid digest
- **THEN** the system prompt holds the ranking rule's text unchanged, and the body lists the stories in the reply's order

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
- **WHEN** the baseline calls the model, and when it calls the fallback model
- **THEN** the system block carries an ephemeral cache marker, no message does, and the request has no `tools`, `tool_choice`, `temperature`, `top_p` or `top_k`

### Requirement: Runs are traced by variant and stage
Each run SHALL be one trace whose run span carries the variant, the outcome, the tokens, the cost and the prompt versions, with each chat span naming its stage.

#### Scenario: Answered run
- **WHEN** a baseline run is answered
- **THEN** its run span names `baseline` and the cost, and its chat span names the stage `digest` and the call's tokens
