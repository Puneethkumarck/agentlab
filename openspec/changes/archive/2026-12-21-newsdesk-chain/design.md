## Context

`WorkflowDigestAdapter` runs any `DigestWorkflow`, and `StageCaller` gives a stage typed output, one repair, the run's budget, guards and fallback. The chain needs several stages and the transitions between them. #98 adds checkpoints between its stages and #99 routes by a story's category after grouping.

## Goals / Non-Goals

**Goals:** the stages of #86's table with their contracts in the domain; an exact count; stages that #98 to #101 can build on.

**Non-Goals:** a workflow framework, checkpoints, any change to the baseline's request.

## Decisions

**D1. Three stages, each given only what it needs.** `select` gets every item and returns numbers. `group` gets the selected items and returns every story in ranking order, each with its items and category. `write` gets the first 10 stories with their items and returns topics and a summary per story number. Code joins group and write into a `DraftDigest`, so the writer can neither change a citation nor the order.

**D2. The category belongs to `group`.** #99 sends each story to its category's writer, and its digest must show the category it was routed by. With the category in `write`, #99 would change the grouping request and the two variants would differ in more than the routing.

**D3. Every selected item is in exactly one story.** Without this rule an item could disappear between the stages, and the count would only look exact. An item that reports two events goes to the one that matters more; the alternative, an item in two stories, leaves the writer unable to tell which event it should write about. The baseline keeps allowing it.

**D4. Contracts in the domain, control flow in the engine** (#86). `Selection`, `Grouping` and `Writing` hold their `problems(...)` and the transition conditions (`isEmpty`, the first 10, the count). `ChainWorkflow` calls the stages and maps `StageReply` to `DigestRun`. No generic state machine: three stages read best as three methods, and #98 decides what a checkpoint needs.

**D5. Limits.** 6 steps: 3 designed calls and 3 repairs, since each stage may need its one. The token budget starts at 80,000 plus 1,200 per item: an item is sent up to three times, against once in the baseline's 400. Timeout 360 s. They are starting numbers, tuned on the development day (#103).

**D6. Prompts of its own.** `select-system`, `group-system`, `write-system`, and one user prompt per stage, with the shared relevance and ranking rules inserted. The rule that feed text is data is one shared prompt, `feed-text-rule`, in all three. `write-system` also holds the relevance rule, because it defines the topics. The baseline's prompts keep their own copy, so its request and recordings stay as they are. The caching rule does not change; a system prompt below the model's smallest cacheable length is simply not cached.

**D7. Cost on the stage's chat span.** `StageObservationFilter` prices the call by the model that answered (`agentlab.call.cost_usd`), next to the token counts Spring AI writes. It applies to stage calls only, so agent 1's spans do not change. A model without a price gets no attribute; the run's total already logs it.

**D8. Scenarios per variant.** A chain scenario is a fixture day's scenario with a variant: `chain-busy` and so on. The check compares the stages called with the ones designed (`select` alone on the quiet day), which also finds a repair. Baseline files keep their names.

**D9. Eval before the hand-off.** The owner's recordings are void when a prompt changes, so the paid eval runs first and settles the prompts (learning of #93).

**D10. A report of how an event went on belongs to the event's story.** The glossary's story is one event, and the fixture README puts the Dunmore coin's first-day figures (item 8 of 2026-02-24) in the story of its launch. The baseline's prompt does not say this and its recording keeps item 8 apart; `group-system` does, and the paid eval merged it. The cost is one point of category accuracy on that day, since item 8 is labelled `market`.

## Risks / Trade-offs

- [An item dropped by `select` is lost for good] → recall is reported per variant; the prompt says to return every in-scope item.
- [Until the owner records, no test replays the real chain] → scripted tests cover every path; the replay tests are the last task group, and the pull request waits for them.
- [Existing callers that name no variant get a slower, dearer digest] → intended (#86); the README says how to ask for the baseline.
