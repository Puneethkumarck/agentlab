# Proposal

## Why

A learner forgets what they read once. The coach should ask a question again just before it is forgotten (issue #274, ADR-0003 of the agent).

## What Changes

- FSRS-7 comes into the domain as a pure function, checked against `fsrs-rs` 7.0.0.
- A learner gets the question that is due, or a new one, and learns when nothing is due until when.
- A learner answers with a rating of their own for now, and learns when the question comes back. Code rates answers from #275 on.

## Capabilities

### New Capabilities
- `coach-reviews`: which question is asked when, and what a review leaves behind.

## Impact

- `agents/coach`: a new domain package, a table, two endpoints, two error codes. Deleting everything about a learner deletes their reviews too.
- `agents/coach/reference/fsrs`: the generator of the reference values. The BSD 3-Clause notice of `fsrs-rs` goes into the jar.
