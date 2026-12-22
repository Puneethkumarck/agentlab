# Proposal

## Why

Agent 4 answers questions about stablecoin law and cites the exact provisions (issue #243, spec #241). Before it can search or answer anything, it has to hold the law as provisions with addresses, and always the version it says it holds.

## What Changes

- A new module, `agents/regulation`, that starts, stores MiCA as provisions in its own Postgres schema and lists the acts it holds.
- MiCA's official consolidated file of 2024-01-09 in the repository, unchanged, with a manifest that names its origin, version, licence and hash.
- A parser for consolidated EU acts: articles, paragraphs and points.
- A Dockerfile, a compose service on port 8083, error codes `AGL-REG-…` and a README.

Out of scope: search (#244), references and defined terms (#248), any model call (#246), other acts (#251, #252).

## Capabilities

### New Capabilities
- `regulation-corpus`: which acts the regulation assistant holds, how they become provisions, when they are stored, and how a caller sees them.

### Modified Capabilities

## Impact

- New: `agents/regulation`, a service in `compose.yaml`, a line in `settings.gradle` and `.gitattributes`.
- No change to the platform or to another agent. The module has no model provider yet; #246 adds it.
