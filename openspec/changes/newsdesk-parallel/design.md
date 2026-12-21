## Context

`StageCaller` makes one checked call and saves it under stage and input. A refusal stops the run in `RunBudgetAdvisor`. `RunContext` is synchronised and reserves a step before each call, so parallel calls keep the step cap. ADR-0003 already allows failed votes.

## Goals / Non-Goals

**Goals:** a variant that differs from the chain only in how items are selected; a run that survives a bad vote and resumes without repeating a good one.

**Non-Goals:** a general fan-out framework; votes as child runs; spreading votes over models.

## Decisions

**D1. `StageCaller.vote(run, messages, input, number, output)`.** The same call as any stage, with two differences. A refusal gives an invalid result, without a repair and without stopping the run. The checkpoint's input ends in `vote=<number>`, since three votes on one item send the same request and would share one row. The headers do not name the vote: the recording matches equal requests by occurrence. The mark travels in the call's tool context, so only calls that ask for it are treated so; every other refusal still ends its run.

**D2. A checkpoint takes its model from its own call.** `save` read the last call of the run, which beside parallel calls may be another one's. A vote of the fallback model could then be saved as the pinned model's and be resumed from. `ModelCalls` puts the model in the response's context and `StageCaller` reads it there.

**D3. One call pool for the news desk.** `FanOut` runs calls on a fixed pool of `newsdesk.calls.max-concurrent` threads, shared by all runs, so two digests at once stay under the cap too. The default is 5, the size of the database pool: a save that finds no connection within 2 seconds is dropped. The caller's trace context goes with each call.

**D4. The fan-out waits for every call it started.** A call that throws keeps the rest of the queue from starting; the ones in flight finish and are saved. Then the first failure is thrown as it was. Without the wait, a late save would renew the lease of a run that already released its key.

**D5. `Votes` in the domain** holds the rules: two of three put an item in scope, a failed vote is a no, and the limit is passed when failed votes times ten exceed all votes, checked once at the end. When the run stopped (budget, timeout, guard), its outcome wins over the votes.

**D6. `group` and `write` are the chain's**, with the same prompts. `write` moves to `StoryWriter`, as `select` and `group` moved to `StoryPlanner`.

**D7. The vote's prompt** holds the relevance rule and one item, and the reply is one boolean. A reason would multiply the output of hundreds of calls that nobody reads.

**D8. Limits.** Steps: three per item, two later stages, and `repair-calls` (default 30) as the allowance. One repair per call, as in the other variants, would double a cap of about 450. Tokens: every vote sends the whole system prompt, about 1,000 tokens, and cached tokens count, so the budget is 80,000 plus 8,000 per item. A resumed run carries the earlier steps, and must ask again for votes that left no usable checkpoint: those of the fallback model and failed ones. Its cap grows by that many (`EarlierRun.stepsToRepeat`), or it would stop short, lose its checkpoints and pay a third time. The carried token budget still bounds the spend. Timeout 600 s. Tuned on the development day (#103).

**D9. The recorder expects three votes per item of the day**, then `group` and `write`. A fourth vote on an item is a repair, and the scenario fails.

## Risks / Trade-offs

- [The first votes start before the system prompt is cached, so up to 5 calls write it] → the caching rule stays the same for every variant; the table shows the tokens.
- [An item is judged without the rest of the day] → that is the pattern; the eval shows its precision and recall.
- [A shared pool lets one long run delay another] → the second run's timeout still bounds it.
