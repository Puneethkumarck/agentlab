## Context

`ChainWorkflow` runs `select`, `group` and `write`. The category belongs to `group` so that this variant can route by it (the chain's design, D2). `StageCaller` saves each valid reply under its stage name and its input, and a recording is replayed by the same two.

## Goals / Non-Goals

**Goals:** a variant that differs from the chain in the writing only, so the table compares the pattern; a resume that repeats no writer call.

**Non-Goals:** parallel writers, a routing framework, any change to another variant's request.

## Decisions

**D1. One call per story.** #86: "each story goes to its category's writer". One call per category holding its stories would be cheaper, but it is four small chains: a writer would still see other stories, and one bad summary would put all of them through the repair. The cost is up to 10 writer calls, each with its own system prompt, against the chain's one.

**D2. `select` and `group` are the chain's.** Same stage names, prompts and checks, moved from `ChainWorkflow` to `StoryPlanner`, which both variants use. Their prompt versions stay under `newsdesk.prompts.chain`, since a second setting could let the two variants drift apart. The request key holds the variant, so the two never share a checkpoint.

**D3. Code routes, over a closed set.** `RouteWorkflow` picks the stage by a `switch` over `Category`, which `group`'s schema and code already limit to four values. AG-A2's general fallback route is not needed: no story can have a fifth category, and a new category does not compile until it has a writer.

**D4. The writer returns no category and no number.** Its reply is `topics` and `summary`. Code knows which story it asked for, takes order, citations and category from `group`, and joins the texts through the chain's `Writing`. So a story's category in the digest is the one it was routed by.

**D5. Each call has its own identity.** The stage is `write-<category>` and the input `stories=<n>`, `n` being the story's place in the digest. No two calls of a run share both, so each has its own checkpoint and recorded reply.

**D6. One writer after the other, in ranking order.** The cap on concurrent calls is #100's. Order makes the trace readable, and a stop leaves the first stories written.

**D7. One shared writer prompt, four guides.** `route-write-system` holds the rules every writer follows, with the summary rules of the chain's writer, and a place for the category's guide (`regulation-guide` and so on). Four whole prompts would drift apart. A guide says which facts matter for its kind of news and to leave out those the feed text does not give.

**D8. Limits.** 24 steps: 12 designed calls (`select`, `group`, 10 stories) and a repair for each, as `newsdesk-digest-api` says. The token budget starts at 120,000 plus 1,200 per item: an item is sent up to three times, as in the chain, and the writer's system prompt up to 10 times. Timeout 480 s. They are starting numbers, tuned on the development day (#103).

**D9. The recorder derives the writer calls from the digest.** How many writers run, and which, depends on `group`'s reply. The check expects `select`, `group`, then one `write-<category>` per story of the digest in its order, which also proves the routing on the real model.

**D10. Eval before the hand-off.** As for the chain: a prompt change voids the recordings, so the paid eval settles the prompts first.

## Risks / Trade-offs

- [Up to 12 calls one after another make the slowest variant so far] → the eval reports latency; #103 flags a variant over 5 minutes.
- [A short writer prompt may fall below the smallest cacheable length, so it is sent whole each time] → the caching rule stays the same for all variants, and the table shows the cache tokens.
- [One story whose writer stays invalid ends the whole run] → ADR-0003 allows no exception here; the finished stories were cheap.
- [Until the owner records, no test replays the real route] → scripted tests cover every path; the replay tests are the last task group and the pull request waits for them.
