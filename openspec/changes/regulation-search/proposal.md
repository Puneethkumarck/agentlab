# Proposal

## Why

The assistant must find the provisions a question is about before it can answer. The owner also wants to run a search without a model call, to see for free why a question found what it found (issue #244, spec #241).

## What Changes

- Each paragraph gets a vector from a small embedding model that runs inside the agent, and an index of its words.
- `POST /v1/searches` returns the best provisions for some words, ranked by meaning and by words in one list, optionally within named acts.
- The corpus is embedded again when the embedding model or the way provisions are split for search changes.

Out of scope: the retrieval report (#245), a model that searches (#246), reranking (#253).

## Capabilities

### New Capabilities
- `regulation-search`: what is searched, how results are ranked, and how a caller searches.

### Modified Capabilities
- `regulation-corpus`: the stored corpus also depends on the embedding model.

## Impact

- `agents/regulation`: a migration that adds search columns, a new dependency on LangChain4j's packaged model (about 140 MB with its native libraries), an endpoint, error code `AGL-REG-0200`.
- The first start takes some seconds longer, while the provisions are embedded.
