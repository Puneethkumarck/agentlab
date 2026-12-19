## Context

The module is one change old and nothing outside this repository uses its name.

## Goals / Non-Goals

**Goals:** one name everywhere. **Non-Goals:** any change in what the agent does.

## Decisions

**D1. The main spec moves with the code.** OpenSpec has no delta for renaming a capability, and removing and adding every requirement would hide that nothing changed. The folder is moved in this change instead.

**D2. Archived changes are not rewritten.** They describe what was true then.

## Risks / Trade-offs

- A leftover of the old name → a search over the tracked files, outside the archive, finds none.
