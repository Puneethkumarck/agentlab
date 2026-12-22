## Context

`NewsdeskEval` runs the committed fixture days only. The development day (2026-12-19) has 19 items, 4 of them labelled in scope, and lives in the private corpus. A weekday has far more items: 17 December has about 100.

## Goals / Non-Goals

**Goals:** settings that come from measurements; the six development-day rows; examples that carry the owner's judgement.

**Non-Goals:** a comparison of the variants (#105), a recall bar (the owner's decision), any look at an eval day, a change of model or effort.

## Decisions

**D1. A named set of days, not free paths.** The eval's first argument may name the set: `fixture-days` (the default) or `development-day`. Each set fixes its dataset, results file, transcript folder and corpus, so a run on captured days cannot write into the fixture table. #105 adds the eval days as a third.

**D2. The corpus folder comes from `NEWSDESK_CORPUS_DIR`, and only for captured days.** Without it the run is refused before anything starts. The fixture days ignore it, as today.

**D3. A round is one run of all six variants on the development day.** The first uses the prompts as they are, so the change has a row to be compared with. A variant run again by itself counts as part of its round, and its cost is listed.

**D4. Examples come from the marks the model got wrong, and carry the owner's reason.** An example is an invented event of the same kind, never the item's words. Where the owner gave no reason, the owner is asked: a guessed reason would be applied to every later day.

**D5. Budgets are measured in the unit the run counts.** `RunBudget` counts input, output, cache-read and cache-write tokens of every call. The method is written beside the numbers in the README.

**D6. Timeouts are projected to a full weekday.** The development day is a quiet Saturday, so its times are scaled to 100 items before the 5-minute flag and the timeouts are set.

**D7. Four positives are few.** One missed item moves recall by 0.25. Rows are reported as counts beside the shares, and the rule is changed for a kind of item, not to reach 1.00.

## Risks / Trade-offs

- The examples come from the day they are measured on, so the second round's scores flatter them. The fixture days show whether they broke anything, and the eval days (#105) will show whether they help.
- Feed text read while tuning may hold instructions. It is data, and is read only through the marks, item numbers and transcripts.
