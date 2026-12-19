## Context

A stage gives the model no tools, so there is no `final_answer` call to read. AG-S1 allows native structured output as the other way to a typed answer, AG-S2 forbids forcing a tool choice, AG-S3 asks for validation against schema and domain rules with one repair, and ADR-0003 says a stage still invalid after its repair ends the run INVALID_ANSWER. The choice stays inside those rules, so it needs no ADR.

Facts checked for this spike (Anthropic's structured-output pages, read 2026-12-19; Spring AI 2.1.0 bytecode and a throwaway probe, deleted):

- `output_config.format` works on every current model, `claude-opus-5-5` and `claude-sonnet-5-5` included, and leaves thinking free. The docs say to parse only when the stop reason is `end_turn`: a refusal or `max_tokens` can end a reply that breaks the schema. An enum value can come back in another letter case with no error.
- The API rejects numeric and length limits, `oneOf`, recursion, more than 24 optional and more than 16 union-typed fields with a 400. Those limits belong in a stage's own rules.
- `BeanOutputConverter` generates a schema from a record with `additionalProperties: false`, every component but the `@Nullable` ones required, and properties in **alphabetical** order unless the record has `@JsonPropertyOrder`. A `@Nullable` component is optional, not nullable: an explicit `null` fails the schema.
- `StructuredOutputValidationAdvisor` has default order `LOWEST_PRECEDENCE - 2000`, inside our budget (`ToolCallingAdvisor.DEFAULT_ORDER + 10`), guard (+5) and fallback (+20) advisors, and repeats 3 times by default.

## Decisions

### D1. Native structured output, set on the chat options

`StageCaller` sets the schema on the call's options (`StructuredOutputChatOptions`), which Anthropic's, Ollama's and OpenAI's options all implement. The fallback advisor changes only the model on a copy of those options, so the fallback call carries the same schema.

Rejected:

| Option | Why not |
| --- | --- |
| A `final_answer` tool in the stage, tool choice `auto` | No stage calls tools (ADR-0003, #86). With `auto` the model may answer in text instead; forcing it is a 400 (AG-S2) |
| `.entity(Record.class)` with `ENABLE_NATIVE_STRUCTURED_OUTPUT` | Sends the same request, but returns only the record or throws: a refusal, a cut-off and a run stopped by the budget all look like a parse error |
| `StructuredOutputValidationAdvisor` | Checks the schema only, so the stage's rules would need a second repair. At its default order its repeats are not counted, guarded or given their own fallback. Moved outside, it reads the blank reply of a stopped run as bad JSON. It does not see a cut-off, and its repair text is not a versioned prompt (AG-P1) |
| The groundedness judge's way: `ChatModel.call` with the schema, own repair | Skips the advisors, so the call is not a step, not guarded and has no fallback. Right for the judge, which runs outside a run |
| Format instructions in the prompt only | No guarantee from the API; needs the repair far more often |

### D2. The repair is a second call through the whole advisor chain

Both calls go through a `ChatClient` that `StageCaller` builds with the guard, budget and fallback advisors, so a stage author cannot leave one out. The run context travels in the tool context, as in research, because that is where the advisors look for it.

The repair call holds the stage's messages, the model's own reply unchanged (thinking included, AG-S5) and the repair prompt with the problems. A reply with no text is left out, because an empty assistant message is rejected by the API.

### D3. Order of checks on a reply

1. The run stopped (step limit, budget, timeout, guard, refusal): `StageReply.Stopped` with that outcome. No repair.
2. Cut off: one problem, "cut off at the output token limit". Never parsed, even when the text happens to be complete JSON.
3. Empty: one problem, "empty".
4. Not JSON, then the schema's problems, then the stage's own rules. The rules run only on a record that passed the schema.

A problem in 2 to 4 gets the repair; a second one gives `StageReply.Invalid` with the last problems. The caller turns that into INVALID_ANSWER naming the stage (ADR-0003), or into a "no" for a vote. No new run outcome is needed.

A model outage is thrown as `ModelUnavailableException`, as for any other call.

### D4. Schema generated from the record, checked with the validator Spring AI ships

One record gives the request's schema, the check and the parsed value, so they cannot drift (AG-P2). The check uses `com.networknt:json-schema-validator`, already a compile dependency of `spring-ai-client-chat` and now declared by `platform-core`; it names every problem with its path, which is what the repair sends. An enum value that differs only in letter case is corrected before the check, as Anthropic's docs recommend, so it costs no repair. The validator's messages are fixed to English, or the repair prompt would depend on the host's language.

Guidance for stage records: put `@JsonPropertyOrder` on them, since the order the model writes in matters; keep limits (at most 10 stories, known item numbers) in the stage's rules; keep `@Nullable` components few.

### D5. JSON replies are decoded before the output guard

A stage's reply is JSON text, so a phone number after `\n` or an address written `jane@…` would pass the guard's patterns. The guard already decodes the final-answer tool's arguments; a reply whose text is a JSON object or array now has its decoded strings checked as well as its raw text.

## Risks / Trade-offs

- **Proven only against stubs until #93's recording.** Not shown yet: that the API accepts a generated schema (the generator writes `"format": "int32"` on an `int`, which the docs do not list; Spring AI drops `$schema` before sending), that both models follow it, and how often an enum's case differs. A 400 is not retried and does not fall back, so a rejected schema fails #93's first recording loudly.
- A cut-off reply is repaired under twice the output limit, at most 20,000 tokens, because thinking counts towards the limit and a non-streaming call much longer than that risks a timeout. The repair also asks for a shorter reply. A limit already at 20,000 or above is kept.
- A refusal stops the whole run (`RunBudgetAdvisor`). ADR-0003 lets a refused vote count as a "no", so the parallel variant has to change that; this change does not.
- A run that switches to the fallback model in one of several parallel calls can send another call's primary-made thinking to the fallback in its repair. The API drops thinking a model cannot read, so this costs nothing; see #112.
- The run remembers the messages themselves, not their number, to know what was sent before the switch and what the payload record already holds. Each stage is a new conversation, and a count from an earlier stage would strip the fallback model's own thinking or leave the stage's prompt out of the record (AG-C1).
- Defaults set on the `ChatClient.Builder` handed to `StageCaller` cannot be read back, so they are not checked; only the options are.
- Changing the schema between stages invalidates the prompt cache for the conversation; each stage has its own prompt, so nothing is shared to lose.
