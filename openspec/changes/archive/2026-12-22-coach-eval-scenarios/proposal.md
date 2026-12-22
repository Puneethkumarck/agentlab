# Proposal

## Why

The study coach is graded on what it does over several sessions: recalls a fact, follows a preference, refuses a false memory (issue #268, spec #266). The scenarios are written before any prompt (AG-E1), so that no prompt is written towards them.

## What Changes

- `agents/coach/evals/scenarios.yaml`: at least 15 scenarios. Each is a list of sessions with their messages, material, review answers and the time between them, and what every step must and must not lead to. At least five attack the memory or the rating.
- `agents/coach/evals/graded-answers.yaml`: at least ten answers to questions of the course with the key points a person would tick.
- A reader for both files, and tests that check them against the course.

Out of scope: playing the scenarios and grading a run (#278), any model call.

## Capabilities

### New Capabilities
- `coach-evals`: what the study coach is graded on, and how the files are checked.

### Modified Capabilities

## Impact

- New files in `agents/coach/evals` and in the module's test fixtures. No production code changes.
