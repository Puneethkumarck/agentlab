## Why

The baseline writes a digest once and nobody reads it before the client does. This change adds the evaluator-optimizer variant: an editor scores each draft and says what to change, and the writer rewrites at most twice, so the comparison shows what a second look buys and costs (#102).

## What Changes

- The **evaluator-optimizer** variant: `draft`, then `edit`, and while the editor's score is below the pass mark, `rewrite` and `edit` again, at most twice.
- When no draft passes, the best-scoring one is the answer, so a strict editor never turns a good day into a failure. The run's span says so and gives the score.
- The results table's editor columns get their numbers.
- The recorder records the five fixture-day scenarios for the variant and checks the editor's replies for injection markers.

Not in this change: the tuned pass mark (#103).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-rules`: the variant's loop, its checks, the editor's verdict in the trace, the approximate count. `newsdesk-digest-api`: its "not found", step cap, stage names and resume. `newsdesk-recorded-replies`: its scenarios and checks. `newsdesk-evals`: what the editor columns count.
- `run-observability`: an agent can add its own attribute to the run span.

## Impact

- `agents/newsdesk`: the variant, prompts, configuration, eval, recorder and docs. `platform-core`: `RunSpan.tag`, `StageInput.drafts`, `RunBudget.plusSteps` (which the parallel variant now uses too, with the same result).
- The other variants' requests do not change, so their recordings stay valid.
- One paid eval run under $3, and one paid recording by the owner.
