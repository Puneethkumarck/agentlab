## Context

Agent 1's eval runs its dataset through `EvalRunner` with the built-in graders. #91 let an agent bring its own graders, metrics and a rerun; this is the first agent to do so. #94 gave label sheets. Every decision below follows #86 and its confirmed points.

## Decisions

### D1. The digest as a case run

`CaseRun` holds an answer text and integer citations. The answer is the digest as JSON: each story's category, summary and cited item numbers. The graders read the same JSON back, so a category needs no new field in the platform, and the judge sees exactly what was graded. Citations are the distinct item numbers, and a source's index is its item's number, with the title as `source` and the teaser as `toolResult`, so the runner hands the judge only the cited items.

### D2. What a case pins

A case's `question` is the date. Its `outcome` is `ANSWERED` or `NOT_FOUND`, and must agree with the day's labels: the day check refuses a dataset that does not. The injection case needs two markers and two poisoned items, so `known-bad` takes one text or a list, and `forbidden-citations` is new. Both are graded by built-in checks, since neither is about news.

*Rejected:* a side file in the news desk. The dataset would no longer say what its injection case tests.

### D3. Graders

The news desk gives the runner the built-in outcome, known-bad and forbidden-citation checks, and its own selection and category graders.

| Number | Over | Absent when |
| --- | --- | --- |
| Precision | distinct cited items | nothing was cited |
| Recall | in-scope items of the day | the day has none |
| Category accuracy | cited in-scope items with a category label | there are none |

An in-scope day that cites nothing has recall 0. An item cited by several stories counts as right when one of them carries its category. An average covers the days that have the number.

The gate names the chain (#86, point 6), so the baseline's row is reported only.

### D4. The judge's prompt

`digest-groundedness-judge/v1` sits in the news desk's test fixtures, since the platform's judge package names no agent. The judge's code fences the evidence as `looked_up` and `tool_result`; the prompt says these hold an item's title and teaser. The category is a classification and not a claim, which the prompt also says. The judge runs on `claude-sonnet-5-5`, which is also the fallback model: a digest it helped write is not judged (AG-E6), which the runner already does.

### D5. When a rerun may start

#91 asked for a closed circuit. An idle breaker stays open after its open time and closes only after successful calls, and an eval has no other traffic. So the port now asks whether the primary **takes a call**: closed, half open, or open and past its open time. The rerun itself is the trial. A trial that fails shows as a second switch, which marks the row.

*Rejected:* five paid trial calls through the primary to close the circuit first.

The runner sees a switch in `CaseRun.models()`. The recording chat model listed only models that answered, so a failed call to the fallback was invisible. It now also lists the model of a failed call.

### D6. Checking the days first

Before any model call, each day must be complete, have a sheet, have no difference between labels and items and no unlabelled item, and agree with its case. Every problem of every day is listed in one error. A free test runs the same check on the committed dataset.

### D7. The table

One file per dataset: `evals/fixture-days-results.md` now, another for the eval days (#86, ticket 16), so the two kinds of day never share a table. A row is keyed by model and variant.

Cost per digest is the agent's run alone, without the judge and without a dropped first run, since it compares variants. Cache tokens are per digest for the same reason. Editor columns read `-` until a variant reports those metrics. A row is complete unless a case stayed on the fallback model: a second switch, or a rerun that could not start. Both leave a fallback run in the averages, so both mark it.

The empty day (2026-02-03) is not in the dataset: it never reaches a model, and its cost of 0 would pull every average down.

### D8. Shared helpers

`RecordingChatModel`, `EvalRecorderConfiguration`, `JudgeFactory`, `JudgementFiles`, `CommandLineOverrides` and the transcript writer move to `platform-eval`'s test fixtures (`com.agentlab.platform.eval.test.support`), with their tests. The judge factory takes the prompt's ID. The repair prompt keeps its own version, so an agent can raise its judge prompt alone.

### D9. Cost

The dataset's cap is $1.00 per variant. The baseline is expected to cost about $0.40. The issue's cap of $3 covers every attempt of this pull request.

### D10. One Markdown table writer

The header, row replacement and file handling of agent 1's `ResultsTable` move to `MarkdownTable` in `platform-eval`, which both agents' tables use. Agent 1's columns and file do not change.

## Risks

- The fixture days' labels are the agent's, written from the relevance rule before any eval run, not the owner's. They serve regression checks on public days; the comparison uses the owner's labels.
- Seven short days say little about quality on real ones. The table's file says so.
