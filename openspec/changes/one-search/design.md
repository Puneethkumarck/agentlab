# Design

## Context

Both variants so far run a tool loop that ends with `final_answer`. The platform's `StageCaller` makes one typed call without tools, checks the reply with code and repairs it once; agents 2 and 5 use it. The merged search finds 37% of the needed provisions among its first 5 and 50% among its first 20.

## Decisions

**One `StageCaller` call.** The reply has the same fields as the arguments of `final_answer`, and the rules are the same `AnswerValidator`. A forced tool call in the loop would also work, but would offer a tool and need the loop's reminder. The run is a workflow run (platform ADR-0003), since there is no final tool to call.

**One adapter, two ways to answer.** `AnswerAdapter` implements the port. It starts the run, reports it to the telemetry and maps model errors. Then it hands over to `ToolLoop` or `OneSearch`, by the variant.

**`final_answer` stays registered.** The platform refuses to start an agent without tools, since its reply to an unknown tool names them. With `one-search` only `final_answer` is registered, and no request offers it. The reply has the same fields in a record of its own, `WrittenAnswer`, since the descriptions of the tool's arguments speak of tools and may not change without new eval runs of the loops.

**20 provisions.** The report shows 19 of 38 needed provisions among the first 20 and 14 among the first 5. The search returns at most 20. The number is fixed before the first paid call and does not change after a result.

**Whole texts, whatever their size.** A long provision found by its own opening words comes back whole, and its points can be results too. The report shows the total, so that the token budget can be checked against it.

**Prompts.** System prompt v4 is for this variant only. The provisions have a prompt of their own, before the question. The files the other variants use do not change, so their eval rows stay valid.

**The guard is called directly.** A stage does not check input by itself. The question is checked before the search, as in the study coach's summary.

**Order of spending.** After the review: four questions, one of them injected and one deciding, read by hand, then the rest. A low pass rate is a result, not a reason to change the number or the prompt. Only a defect in the code is.

## Risks

- The pass rate will probably be far below the loops', since half of the needed provisions are not among the 20. That is what this variant is there to show.
- `giveaway-wallet` and others may be answered from the model's own knowledge of MiCA. Code refuses citations of what was not given, so such answers fail or become "not found".
