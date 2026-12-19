## Context

#86 fixes the API, the rules, the outcomes and where the code lives; ADR-0003 fixes when a workflow has met its goal; `platform-stage-output` fixes how a stage gets typed output. This design settles what they leave open. None of it contradicts an ADR.

Facts checked (Spring AI 2.1.1 bytecode; Anthropic's prompt-caching and schema-rules pages, read 2026-12-19):

- `AnthropicChatModel` puts the options' `httpHeaders` on each request, and `AnthropicChatOptions.mutate()` copies them, so they survive the fallback advisor and the repair.
- The shortest prefix Opus 5.5 and Sonnet 5.5 cache is 512 tokens. A shorter one is processed uncached with no error.
- Properties come back in schema order, required ones first. Limits on numbers, lengths and array sizes are a 400.
- `StopRules.afterReply` ends a run whose reply crosses the token budget even when the reply is valid. That is AG-L3's order, kept by ADR-0003.

## Decisions

### D1. Stage and input travel as request headers

`StageCaller.call` takes a `StageInput` (a kind, `items` or `stories`, and their numbers). On Anthropic options it sets `X-Stage: digest` and `X-Stage-Input: items=1,2,3`. The repair repeats both, so it is the second occurrence of the same key, which is what #92 counts.

| Option | Why not |
| --- | --- |
| A line at the start of the user message | The model reads it, so a test aid could change the digest, and it would be prompt text in Java (AG-P1) |
| The request's `metadata.user_id` | Meant for an end user's ID, which Anthropic uses for abuse checks |
| The items as found in the prompt | Breaks when the prompt's wording changes, which #92 forbids |

The names hold no project name, since they reach the provider. The numbers are a few hundred at most, about 1 KB. Other providers get no header: the news desk runs on Anthropic only (D7). Recordings keep their format here; #92 stores the two values beside each reply.

### D2. Variant and stage in the trace

`RunTelemetry.start` gets an overload with the variant: `agentlab.run.variant` on the run span and `variant` in the summary line, absent for agent 1. `StageCaller` puts the stage name in the tool context beside the run, and an `ObservationFilter` copies it to the chat span as `agentlab.stage`. The chat span already has the call's tokens, and the run span the totals and cost.

### D3. One port, one shell, one workflow per variant

`DigestEngine.digest(NewsDay, Variant)` is implemented by `WorkflowDigestAdapter`, the shell every variant shares: it starts the run and its span, ends a day with no items as "not found" without a model call, maps provider failures to domain exceptions, and finishes the span on every path. It picks the variant's `DigestWorkflow` from a list, as the standards ask instead of a switch. `BaselineWorkflow` is the one-stage case: call the stage, and turn its `StageReply` into the final state. The chain adds stages inside its own workflow, so no general state-machine type is written before a second stage exists.

### D4. Domain checks, infrastructure record

The stage's record (`DigestReply`, with `@JsonPropertyOrder`) is an infrastructure type, since the domain may not use Jackson. MapStruct maps it to the domain's `DraftDigest` (item numbers), which returns its own problems against the day, and those are the stage's rules. The rules need only the draft's data, so they sit on it instead of in a service. A valid draft becomes a `Digest`, whose citations are the feed items themselves. The order of fields is citations, category, topics, summary, so the model picks a story's items before it writes about them.

Problems: more than 10 stories; a story with no citation, an item number the day does not have, a number cited twice in one story, no topic or a blank summary; a negative count; a count above 0 with fewer than 10 stories. The same item in two stories is allowed: a roundup may report two events.

No stories and a count of 0 is "not found" (ADR-0003: the state that carries the answer).

### D5. Prompts

`relevance-rule/v1` and `ranking-rule/v1` are files of their own. `baseline-system/v1` has a slot for each, and `news-day/v1` is the user message with the numbered items. A run records all four versions. Each item is fenced with its title and teaser escaped, and the system prompt names the fence as data. Examples in the prompts are invented and not taken from a fixture day (AG-P7).

### D6. Budget

Baseline: 2 steps (one call, one repair) and 240 s. The token budget is 40,000 plus 400 per feed item. #86 says "an amount per feed item"; the base is needed because a day of one item still has to pay for the prompt and for up to 8,192 output tokens, and 16,384 in the repair of a cut-off reply. These are starting numbers, tuned on the development day (#103).

### D7. Options and caching, one rule

`StageOptionsFactory` builds the options for every stage of every variant: pinned model, output limit, effort, and the system block as the cache breakpoint (`SYSTEM_ONLY`, as no stage has tools). The day's items stay after the breakpoint. Only Anthropic's model IDs are configured, so another `CHAT_MODEL` fails at startup with the platform's message; #86 pins one model for every variant.

### D8. HTTP statuses

The date is in the body, so the standards' table gives 400 for a day not captured, too many gaps and an unknown variant. A day not ready yet is 409, "not eligible now": the same request may succeed later. Codes 0200 to 0203 in #86's order; 0204 is left for the request key (#98).

### D9. The use-case handler

`DigestHandler` in `application.digest` reads the day, turns the three refusals into typed exceptions and adds the gap list to the result. Gaps never reach the engine: `DigestEngine` takes only the `NewsDay`.

### D10. Fixture days

2026-02-13 is quiet (items, none in scope) and 2026-02-20 is busy (12 in-scope stories). Each has three captures of its own between two existing groups, with `ledger`, `tollgate` and `settlements` only, so no undated feed's history changes. The existing days' tests prove that nothing moved.

### D11. Recording and the hand-off

Five scenarios: ordinary, near-duplicates, injection, busy (answered) and quiet (not found). The recorder fails a scenario that misses its outcome, needs a repair, comes from another model, cites a poisoned item or, for the busy day, shows fewer than 10 stories. For each reply it prints the stop reason, the output tokens against the limit, and the enum values written in another letter case, because those are #89's open questions. A 400 for the schema fails the task with the provider's message.

Tasks 1 to 7 end at the hand-off and pass the fast gate with no recording present. The tests that read recordings are group 8.

## Risks / Trade-offs

- [The API may ignore or reject the headers] → the first recording shows it; nothing else depends on them.
- [The system prompt may be under 512 tokens and silently not cached] → the recording's usage shows cache writes; the prompt is longer than that by design.
- [The relevance and ranking judgement is the model's] → tests check what code decides; the eval (#96) measures the rest.
- [The count of stories not shown is the model's] → the body marks it approximate.
