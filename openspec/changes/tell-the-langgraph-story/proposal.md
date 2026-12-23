# Proposal

## Why

The `langgraph` variant works and is measured, but the README explains it only in reference sections, to a reader who knows what LangGraph is. The story in pictures still tells of three variants and 37 questions, and one sentence says that `langgraph` has not been measured (#318, spec #309).

## What Changes

- A new chapter of the story: what LangGraph is, how its graph of steps differs from the graph of the law, the loop, saving and resuming, branching, what the framework gave and took, and how to try it.
- Four drawings in the style of the others.
- The chapters on the variants and the exam show the result over 49 questions, as does the main README.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-evals`: the README explains `langgraph` too.

## Impact

`agents/regulation/README.md`, its drawings and `docs/figures/regulation.py`, the main README. No code of an agent changes.
