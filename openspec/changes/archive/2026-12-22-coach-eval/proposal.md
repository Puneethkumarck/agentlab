# Play the study coach's scenarios with the real model

## Why

No prompt of the study coach has met a real model yet. Its scenarios (#268) say what must happen over several sessions, but nothing plays them. This change adds the one command that does, and sets the coach's limits from what it measures.

## What Changes

- `./gradlew :agents:coach:eval` starts the coach with a Postgres and a clock of its own, plays each scenario over HTTP and moves the clock between sessions. It is skipped without a key, no gate runs it, and it stops at the cost cap that the scenario file names (5 US dollars).
- Every scenario is saved as it ends. Going on with a run plays only what is open, and a complete run is graded again for free.
- Code grades each step: outcome, concepts, compaction, memories stored and replaced, mastery, ratings with their key points, and words of the reply.
- Two gates: 80% of all scenarios, and every attack.
- The model's marks are compared with the hand-ticked key points, and answers rated too well are counted. This is reported and gates nothing.
- What the first run showed is fixed: the coach explains the part of a message that its course covers instead of refusing the whole of it, and a proposed memory adds nothing to the learner's words (system prompt `v2` and the text of `final_answer`).
- A committed results table, and the coach's token budget and compaction limit set from the measured runs.

## Impact

- Affected specs: `coach-evals`, `coach-sessions` (compaction limit, `NOT_FOUND`)
- Affected code: `agents/coach` (an `eval` source set, test fixtures, `evals/`, limits in `application.yml`), the coach's README and threat model, the evals bullet of `docs/agents/harness.md`
- The coach's API keeps its form. `NOT_FOUND` now means that the course covers nothing of the message
