# Proposal

## Why

A learner who rates themselves is too kind or too strict. The coach should read the answer and say what it covers and what it misses (issue #275, ADR-0003 of the agent).

## What Changes

- An answer is free text. One model call marks which key points it makes, with the words that do. Code checks the words and derives the rating.
- A learner can ask for the hint of a question. That caps the rating at hard.
- **BREAKING**: a learner no longer sends a rating.

## Capabilities

### Modified Capabilities
- `coach-reviews`: answers are marked by a model and rated by code, and hints exist.

## Impact

- `agents/coach`: one more kind of run with its own prompt, limits and trace; a table; two endpoints in place of one. The threat model gets the answer that asks for a good rating.
