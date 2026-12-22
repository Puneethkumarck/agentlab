# Proposal

## Why

Reviews say how well a learner knows each question, but neither the learner nor the coach can see what that means for a concept, or what to study next (issue #276).

## What Changes

- Code estimates the mastery of each concept from the reviews alone.
- An endpoint shows each concept's mastery, its state and its due questions.
- New questions come only from concepts whose prerequisites are mastered. Until now, one review of a prerequisite was enough.
- The model can look the progress up in a turn.

## Capabilities

### New Capabilities
- `coach-mastery`: what a learner has mastered, and what is ready next.

### Modified Capabilities
- `coach-reviews`: where new questions come from.

## Impact

- `agents/coach`: a domain package, one endpoint, one read-only tool, the system prompt. No new table and no new model call.
