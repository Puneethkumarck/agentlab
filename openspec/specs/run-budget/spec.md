# run-budget Specification

## Purpose

Bounds every agent run by a run budget of steps, tokens and wall-clock time, and ends a run that hits a limit or stagnates with a typed run outcome instead of an exception.

## Requirements

### Requirement: Run budget
The run package SHALL hold a `RunBudget` of maximum steps, a token budget and a wall-clock timeout, defaulting to 10 steps, 60,000 tokens and 120 s, and SHALL reject a non-positive limit.

#### Scenario: Defaults
- **WHEN** the default budget is taken
- **THEN** it allows 10 steps, 60,000 tokens and 120 s

#### Scenario: Non-positive limit
- **WHEN** a budget is built with zero steps, zero tokens or a zero timeout
- **THEN** construction fails

### Requirement: Step
A step SHALL be one model call plus the tool calls its reply asks for; tool calls asked for in one reply, in parallel, SHALL belong to the same step. The tokens a step uses SHALL be the total tokens the model call reports, summed over the run, and a reply with no usage SHALL count zero. In a workflow every model call SHALL be a step, those made in parallel included.

#### Scenario: Parallel tool calls
- **WHEN** one model reply asks for `wiki_search` and `exchange_rate` together
- **THEN** the run has taken one step

### Requirement: Stop rules in order
The stop rules SHALL be evaluated in this order: step cap, budget (tokens, then wall clock), goal met, stagnation (AG-L3). Before each model call, the run SHALL stop with `STEP_LIMIT` when it has reserved its maximum steps, with `BUDGET_EXHAUSTED` when its tokens used reach the token budget, and with `TIMEOUT` when its elapsed time reaches the timeout. After each model reply, the run SHALL stop with `BUDGET_EXHAUSTED` or `TIMEOUT` on the same conditions; otherwise a reply that calls the goal tool SHALL let the run go on to its end, and otherwise a reply whose set of tool calls equals the previous step's SHALL stop the run with `STAGNATED`. A workflow run has no goal tool, so after a reply only the budget rules SHALL apply to it (ADR-0003).

#### Scenario: Answer on the last step
- **WHEN** the budget allows 3 steps and the third reply calls the goal tool
- **THEN** no rule stops the run

#### Scenario: Step beyond the cap
- **WHEN** the run has taken 3 steps of a 3-step budget and would make another model call
- **THEN** the run stops with `STEP_LIMIT` and the call is not made

#### Scenario: Budget before goal
- **WHEN** a reply calls the goal tool and takes the tokens used to the token budget
- **THEN** the run stops with `BUDGET_EXHAUSTED`

#### Scenario: Goal before stagnation
- **WHEN** two replies in a row call the goal tool with the same arguments
- **THEN** stagnation does not stop the run

#### Scenario: Workflow reply with no goal tool
- **WHEN** a workflow run gets two replies in a row without tool calls, within its budget
- **THEN** no rule stops the run

### Requirement: Stagnation
Stagnation SHALL be two consecutive steps whose sets of tool calls are equal and not empty, comparing tool names and arguments; arguments that are JSON SHALL compare by content, regardless of key order or whitespace.

#### Scenario: Same calls in another order
- **WHEN** step 1 asks for `a({"x":1,"y":2})` and `b({})`, and step 2 asks for `b({})` and `a({"y":2, "x":1})`
- **THEN** the run stops with `STAGNATED` after step 2

#### Scenario: Different arguments
- **WHEN** two consecutive steps call `wiki_search` with different queries
- **THEN** the run does not stagnate

### Requirement: Budget advisor
`platform-core` SHALL provide a run budget advisor, ordered after the tool-calling advisor, that applies the stop rules on every model call of the framework loop for any request that carries a run context, records the stop outcome on the run context, and ends the loop by returning a reply with no tool calls, so that no stop throws an exception. A stopped reply's tool calls SHALL NOT run. A request without a run context SHALL pass through unchanged.

#### Scenario: Loop ends on a stop
- **WHEN** the advisor stops a run after a reply that asks for a tool call
- **THEN** the tool is not called, the loop makes no further model call, and the run context holds the stop outcome

### Requirement: Reply to step
`platform-core` SHALL provide one function that turns a model reply into its `Step` (the set of tool calls, with JSON arguments in canonical form) and one that gives its total tokens (zero when the reply has no usage), used by the budget advisor and by any hand-written loop.

#### Scenario: Same step from both callers
- **WHEN** a reply asks for `search({"q":"a","n":1})` and `search({})`
- **THEN** the function gives the step with `search({"n":1,"q":"a"})` and `search({})`, whichever loop calls it

### Requirement: Stops are audited
The run context SHALL write one audit event when its stop outcome is first set, by a stop rule or a guard trip, carrying the run ID, the outcome, and the steps, tokens and elapsed time used when it was set. Replies of parallel calls still in flight then SHALL add their tokens to the run, not to that event; the run summary holds the final numbers. Later checks that return the same stop SHALL NOT write it again, whichever loop runs.

#### Scenario: Stop audited once
- **WHEN** a run stops with `BUDGET_EXHAUSTED` and the loop checks the stop twice more
- **THEN** exactly one run-stopped event with the run ID and `BUDGET_EXHAUSTED` is audited

### Requirement: Guard trip recorded on the run
The run context SHALL accept a guard trip, which sets its stop outcome to `GUARD_TRIPPED` unless a stop is already set, so every later before-call check stops the run.

#### Scenario: Trip then next call
- **WHEN** a guard trips and the loop asks whether it may call the model
- **THEN** the answer is a stop with `GUARD_TRIPPED`

### Requirement: Refusal recorded on the run
The run context SHALL accept a refused reply: it adds the reply's tokens, its step being counted when it was reserved, and sets the stop outcome to `MODEL_REFUSED` unless a stop is already set, auditing it like any other stop. A reply is refused when its finish reason is `refusal`, case ignored. The budget advisor SHALL stop the run on a refused reply, unless the call is a vote: then it adds the tokens, applies the after-reply stop rules and lets the run go on.

#### Scenario: Refused reply
- **WHEN** the model replies with finish reason `refusal` during a run
- **THEN** the run's stop outcome is `MODEL_REFUSED`, one stop event is audited, and the next before-call check stops the run

#### Scenario: Already stopped
- **WHEN** a guard has tripped and the model then replies with a refusal
- **THEN** the stop outcome stays `GUARD_TRIPPED`

#### Scenario: Refused vote
- **WHEN** a vote is refused
- **THEN** its step and tokens count, no stop is set, and the run's next call is made

### Requirement: Step reserved before its call
The run context SHALL apply the before-call stop rules and count the step in one operation, before the model call is made, so that parallel calls never take more steps than the budget allows. A call refused a step SHALL NOT be made and SHALL NOT count. A reserved step SHALL stay counted when its call fails, with no tokens; a call's retries and its move to the fallback model SHALL belong to its one step.

#### Scenario: More parallel calls than steps left
- **WHEN** a run with 3 steps left makes 8 model calls at once
- **THEN** exactly 3 calls reach the model, the run has taken its maximum steps, and it stops with `STEP_LIMIT`

#### Scenario: Call fails
- **WHEN** a reserved step's model call fails after its retries
- **THEN** the run has taken one step and used no tokens

#### Scenario: Reply after the run stopped
- **WHEN** a reply arrives after another call has stopped the run
- **THEN** its tokens are added to the run and the stop outcome does not change

### Requirement: Workflow run
A run SHALL be marked as a workflow when it is started, by naming no goal tool. A run started for a tool loop SHALL name its goal tool. A workflow's goal SHALL be met by the state machine that drives it, not by a stop rule (ADR-0003).

#### Scenario: Started as a workflow
- **WHEN** a run is started as a workflow
- **THEN** it has no goal tool, and the budget, guard and refusal rules apply to it as to any run

### Requirement: A resumed run carries over steps and tokens
A resumed run SHALL start with the earlier run's steps and tokens counted against its step cap and token budget, and with its whole timeout ahead of it. Only calls that got a reply SHALL be carried over as steps.

#### Scenario: Step cap across runs
- **WHEN** a run with a cap of 6 resumes one that used 5 steps
- **THEN** it may make one model call, and the next ends it `STEP_LIMIT`

#### Scenario: Time
- **WHEN** a run resumes one that timed out
- **THEN** its elapsed time starts at zero

### Requirement: A child run spends a share of its parent
A run SHALL be able to start a known number of child runs. When a child starts, its token budget SHALL be the parent's tokens that are neither used nor held by a running child, divided equally among the children not yet started, itself included; its timeout SHALL be the time the parent has left. When a child ends, what it did not use SHALL be free for the next ones. A child SHALL NOT make another call once its tokens reach its share. No child SHALL start when the parent has stopped, or has no step, token or time left; the parent then stops with that limit.

#### Scenario: Equal shares
- **WHEN** a parent with 1,000 tokens left starts two of five children
- **THEN** each gets 200

#### Scenario: Unused tokens return
- **WHEN** the first child of two used 100 of its 500 tokens and ended before the second started
- **THEN** the second gets 900

#### Scenario: Share used up
- **WHEN** a child's reply takes its tokens to its share
- **THEN** the child stops with `BUDGET_EXHAUSTED`, and the parent has not

#### Scenario: Nothing left
- **WHEN** the parent has used its token budget and a child would start
- **THEN** none starts and the parent stops with `BUDGET_EXHAUSTED`

### Requirement: A child's use counts as its parent's
Every step, token and model call of a child run SHALL count for its parent at once. The parent's step cap, token budget, timeout and stop SHALL bind the child before each of its calls. Whoever started the child SHALL be able to end the parent with the child's outcome; that stop SHALL be audited under the parent's ID, and the child's own stop under the child's. A guard's decision about a child's text SHALL be audited under the parent's ID, the one a client knows. A child run SHALL NOT start children.

#### Scenario: Parent's step cap
- **WHEN** the parent has one step left and two children each want to call the model
- **THEN** one call is made and the other child stops with `STEP_LIMIT`

#### Scenario: Parent stopped
- **WHEN** a run was ended with the outcome of one child and another child wants to make its repair call
- **THEN** that call is not made

#### Scenario: Usage
- **WHEN** two children made one call each
- **THEN** the parent has two steps more, their tokens and both calls

### Requirement: A tool loop can go on with what it had used
A tool-loop run SHALL be able to start with the steps, tokens, last step and choice of model of an earlier part of the same run. Its limits SHALL count from there; its time SHALL start again.

#### Scenario: Steps carried over
- **WHEN** a loop with a limit of 3 steps starts with 2 used
- **THEN** it makes one more model call and then stops with `STEP_LIMIT`

#### Scenario: Same lookups as before the stop
- **WHEN** the first reply after going on asks for the lookups of the last step before
- **THEN** the run stops with `STAGNATED`
