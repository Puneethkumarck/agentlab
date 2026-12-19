# Proposal

## Why

The Code Tour crashes on a diff that is not UTF-8, and both artifacts count at most 100 files of a pull request without saying so (issue #109).

## What Changes

- Bytes of the diff that are not valid UTF-8 are replaced instead of stopping the render.
- Both scripts read the file list from the paged pull request files endpoint, so every file is counted.

## Capabilities

### New Capabilities

### Modified Capabilities
- `pr-artifacts`: complete file counts, and diffs in any encoding.

## Impact

- `.claude/skills/pr-artifact/`: `assessment.py`, `render.py`, a shared `pull.py` and tests.
