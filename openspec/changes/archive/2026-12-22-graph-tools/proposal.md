# Proposal

## Why

The law's references and defined terms are stored (#248), but the model cannot use them. It searches again for what a provision already points to. Issue #249 lets it walk the law, which is the agentic graph RAG the owner asked for, and measures whether that helps.

## What Changes

- Two read-only tools: `follow_references`, one step out of or into a provision, and `look_up_term`, a term's definition in the acts held.
- A setting `regulation.variant` picks the tools together with the system prompt. `graph` is the default and `search` stays selectable, with the tools and prompt it was measured with.
- The eval takes the variant, grades a saved run by the rules of the variant it was made with, and fails under 80% for `graph`.
- Both variants are run and shown in the results table.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-answers`: the two tools, the variants, and the limit to acts for both tools.
- `regulation-evals`: path rules of the graph variant, choosing a variant, and the gate.

## Impact

- `agents/regulation`: domain (lookups and a port to the stored structure), jOOQ adapter, engine tools, prompt `regulation-system` v2, settings, eval fixtures, README, threat model, glossary. No migration: the tables exist.
- Paid runs: at most $3 a run and $10 in all.
- A graph extracted by a model (#256), the variant with one search (#250) and the comparison (#255) are not part of this.
