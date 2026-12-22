# Proposal

## Why

Two variants let the model choose its lookups. Nothing yet shows what that choice is worth against plain RAG: search once with the question, and answer from what comes back. Issue #250 builds that baseline, which ADR-0002 names as the first of the three variants.

## What Changes

- `regulation.variant` gets the value `one-search`. Code searches once with the question, and the model answers in one call, without tools.
- The number of provisions the model gets is a setting. The free retrieval report chooses it, and also shows how much text it is.
- The eval asks this variant, with a path rule of its own: no lookup by the model.
- `graph` stays the default. The prompts and tools of the other two variants do not change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-answers`: the third variant.
- `regulation-evals`: its path rule, and the size of the results in the retrieval report.

## Impact

- `agents/regulation`: an engine that makes one typed model call through the platform's `StageCaller`, system prompt v4, a prompt for the provisions, settings, eval fixtures, retrieval report, README.
- Paid runs: at most $3 a run and $6 in all.
- The comparison of all variants is #255.
