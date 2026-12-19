## Why

The news desk can build a digest, but nothing says whether it is a good one. #96 grades each variant on labelled days, so the variants to come (#97 to #102) are compared on the same numbers, and every prompt change shows its effect before it merges (AG-P3).

## What Changes

- A news desk eval task, `:agents:newsdesk:eval`: paid, local, key-gated, with a cost cap. The nightly workflow does not run it.
- A public dataset of seven labelled fixture days, the injection day included (AG-E3), with their label sheets.
- Graders for selection (precision gated at 0.8, recall reported) and category accuracy (reported).
- The platform's groundedness judge on digests, with a prompt of its own. Reported as uncalibrated, never gated.
- A results table with one row per variant.
- A check of every day's labels before the first model call.
- `platform-eval`: a case may name several known-bad texts and the citations it must not hold, and a rerun after a model switch may start once the primary's circuit lets a call through (it had to be closed, which never happens without other traffic).
- The eval helpers agent 1 wrote that name no agent (the recording chat model, the judge factory, the judge files, the argument merge) move to `platform-eval`'s test fixtures, so both agents use one copy.

## Capabilities

### New Capabilities
- `newsdesk-evals`: how the news desk's variants are graded on labelled days, and what the results table says.

### Modified Capabilities
- `eval-harness`: several known-bad texts, forbidden citations, and when a rerun may start.

## Impact

- `platform-eval` (dataset format, answer graders, rerun, test fixtures), `agents/research` (imports; a run whose calls failed now lists the models it asked), `agents/newsdesk` (eval source set, test fixtures, fixture days' labels, README), `docs/agents/harness.md`.
- One paid run of the baseline on the fixture days, under the issue's $3 cap.
