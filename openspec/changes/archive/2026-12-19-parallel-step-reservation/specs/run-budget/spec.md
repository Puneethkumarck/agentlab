## ADDED Requirements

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

## MODIFIED Requirements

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

### Requirement: Stops are audited
The run context SHALL write one audit event when its stop outcome is first set, by a stop rule or a guard trip, carrying the run ID, the outcome, and the steps, tokens and elapsed time used when it was set. Replies of parallel calls still in flight then SHALL add their tokens to the run, not to that event; the run summary holds the final numbers. Later checks that return the same stop SHALL NOT write it again, whichever loop runs.

#### Scenario: Stop audited once
- **WHEN** a run stops with `BUDGET_EXHAUSTED` and the loop checks the stop twice more
- **THEN** exactly one run-stopped event with the run ID and `BUDGET_EXHAUSTED` is audited

### Requirement: Refusal recorded on the run
The run context SHALL accept a refused reply: it adds the reply's tokens, its step being counted when it was reserved, and sets the stop outcome to `MODEL_REFUSED` unless a stop is already set, auditing it like any other stop. A reply is refused when its finish reason is `refusal`, case ignored. The budget advisor SHALL stop the run on a refused reply.

#### Scenario: Refused reply
- **WHEN** the model replies with finish reason `refusal` during a run
- **THEN** the run's stop outcome is `MODEL_REFUSED`, one stop event is audited, and the next before-call check stops the run

#### Scenario: Already stopped
- **WHEN** a guard has tripped and the model then replies with a refusal
- **THEN** the stop outcome stays `GUARD_TRIPPED`
