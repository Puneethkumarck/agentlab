## Context

`eval` saves one run of one variant in a folder and can grade it again for free. `results.md` keeps the latest run of each variant.

## Goals / Non-Goals

**Goals:** a comparison that anyone can repeat for free from the saved runs, by the rule that was fixed before.

**Non-Goals:** switching the default; new questions; repeated runs in the eval itself.

## Decisions

- **A separate free task over nine folders.** The eval already goes on with a broken run and caps the cost of each. Repeating inside it would mix three runs in one folder and one cap.
- **The questions stay as they are.** The rule and the marks were fixed before any run. Adding questions because search fails them would decide the result by choice. The report says that the questions may be too easy to show a difference.
- **Graded again when compared,** so all nine runs meet the same labels and checks.
- **A run made earlier the same day counts** when its settings are the same; the task checks that.
- **"Better" is a higher number of deciding questions passed.** The report gives the counts, since one question of eleven is 9 points.

## Risks / Trade-offs

- [All variants with a loop pass everything] → that is a result: the report says so, and cost and time are what is left to compare.
- [An outage in a run] → the run goes on later from its folder.
