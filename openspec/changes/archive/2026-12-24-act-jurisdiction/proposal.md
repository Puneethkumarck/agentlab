# Proposal: every act has a jurisdiction and its own notice

## Why

The assistant will hold the law of more countries (spec #381, ADR-0007). An answer has to say whose law each claim is about, and the one fixed notice about EU and US texts cannot speak for a translation or a personal copy.

## What Changes

- The manifest gives each act a jurisdiction, a notice on the legal standing of its text, and the later amendments the text lacks. The EU and US acts get theirs.
- The list of acts, search results, cited acts and claims carry the jurisdiction; the list of acts and cited acts also carry the notice and the missing amendments.
- The notice of the list of acts stays, now made of the notices of the acts held.
- The page groups the acts by jurisdiction, and shows the jurisdiction with each claim and search result, and the notice with each act.
- The API only gains fields. The prompts do not change (#385 does that).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-corpus`: the manifest and the list of acts.
- `regulation-answers`: what code writes into an answer.
- `regulation-search`: what a result holds.
- `regulation-web-page`: how acts, claims and results are shown.

## Impact

- **Database:** three columns of the acts, filled at the next start, because the changed manifest has a new hash. Answers saved before get the fields of the acts they cite.
- **Saved runs:** an unfinished `langgraph` run starts anew once, as after any change to the corpus.
