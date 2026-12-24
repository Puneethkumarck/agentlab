## Why

Some regulators allow only a personal copy of their rulebook. This repository is public, so such an act cannot be committed, but the owner wants to ask about it (ADR-0007, #388).

## What Changes

- The manifest says of every act whether it is local. The file of a local act is looked for in a folder of its own, `corpus-local`, which git and the image build ignore.
- File there and matching its hash: the act is held like any other, and the list of acts marks it as local. File missing: the agent starts without the act, and the list names it as not present here, with its origin and terms. File different: the start fails and names the file.
- Adding or removing a local file replaces what is stored at the next start.
- The page shows both.
- A test fails when a committed report, recording or picture names a provision of a local act. Reports, evals and recordings are made from committed acts only.

No real act is local yet. Everything is built and tested with a made-up one.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-corpus`: acts held on one machine only, the check of committed files, and what the list of acts says
- `regulation-web-page`: the page marks local acts and names those not present

## Impact

The corpus folder adapter and its settings, the list of acts (`GET /v1/acts` gains `local` on each act and a list `notPresent`), the page, `.gitignore`, `.dockerignore`, the README. No change of the database: which acts are local is read from the manifest.
