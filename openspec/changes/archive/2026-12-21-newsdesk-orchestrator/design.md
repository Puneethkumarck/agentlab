## Context

`RunContext` bounds one run: steps, tokens, time, the calls made, the switch to the fallback model and the checkpoints. `FanOut` runs calls on one pool for the whole news desk and waits for those in flight. The route already writes one story per call, one after the other, as steps of the run.

## Goals / Non-Goals

**Goals:** workers that cannot starve each other or overspend together; a run whose cost, steps and checkpoints include its workers'; dashboards that still count one digest as one run.

**Non-Goals:** children of children, children of a tool loop, a model that decides how many workers start.

## Decisions

**D1. One stage, `plan`, picks, groups and orders.** #86 gives the variant one planning call. It gets every item of the day and returns stories with items and category, as `group` does. An item in no story is out of scope, so the check differs from `group`'s: only items of the day, none twice, no empty story. No story at all ends the run "not found". The plan carries no instructions for a worker: they would be model text made from strangers' text.

**D2. A worker returns topics and a summary only.** Order, category and citations come from the plan, so a worker sees and can cite only its own story's items. It uses the route's request text and reply schema, with a system prompt of its own that has no category guide.

**D3. `ChildRuns` hands out the shares.** `run.children(count, maxSteps)` gives an object whose `start()` returns the next child. Its tokens are what the parent has not used and no running child still holds, divided by the children not yet started, this one included. That is one operation under the parent's lock, so five workers that start together never get more than there is. `end(child)` gives back what the child did not use. A child's timeout is the time the parent has left.

**D4. A child reports to its parent as it goes.** Steps are reserved at the parent first, so the parent's step cap, budget and clock bind the child. Tokens, calls and the switch to the fallback model go to the parent too. Run cost, the eval's rerun rule and the carried usage of a checkpoint then need no change. Locks are always taken child first, then parent. Each child keeps its own history at its first call to the fallback model, since its messages are not those of the child that switched the run.

**D5. The share is checked like any token budget:** after a reply. One reply may pass it, and the child then stops `BUDGET_EXHAUSTED`. It never makes another call.

**D6. The workflow decides what a failed worker means.** `RunContext.stopWith(outcome)` ends the parent with the child's outcome and audits it under the parent's ID. The first failure wins and no queued worker starts after it; the ones in flight finish, so their replies are saved. A worker whose reply is still invalid ends the run `INVALID_ANSWER` at stage `write-story`. Whatever stopped the parent first is the answer, so the response, the span, the audit log and the choice to keep the checkpoints agree. An outage is thrown as today, unless the run has already ended: it is then only logged.

**D7. Saved stories are read before the shares are made.** `StageCaller.saved` reads a checkpoint without a call. A resumed run starts workers only for stories that have none, so the "workers still to run" are really those.

**D8. A resumed run's step cap grows by the calls it must repeat**, as the parallel variant's does. Without it a run that moved to the fallback model could stop short: the plan and ten stories by the fallback model are 11 carried steps of a cap of 22, and one repair would end the resumed run and delete its checkpoints.

**D9. A child run has a span, not a run's metrics.** The observation has another name (`agentlab.child.run`), since the run timer and the run counters are made from `agentlab.run`. It carries the child's and the parent's ID, the outcome, steps, tokens and cost. No summary line: its numbers are in the parent's.

**D10. Limits.** Steps: one plan, ten workers, a repair for each: 22. A worker gets 2. Tokens: 120,000 plus 1,200 per item, as the route, which gives each of ten workers about 12,000. A route writer used about 1,500, and a reply at the output limit still fits. Timeout 360 s. Tuned on the development day (#103).

**D11. The recorder** matches the worker calls by their story, since they finish in any order: `plan` first, then each story exactly once.

## Risks / Trade-offs

- [One call that picks, groups and ranks may do each less well than the chain's] → that is the pattern; the eval shows it.
- [Workers that start together each write the system prompt to the cache] → the caching rule stays the same for every variant; the table shows the tokens.
- [A run with few tokens left gives every worker too little] → the run ends `BUDGET_EXHAUSTED`, as a run without workers would.
