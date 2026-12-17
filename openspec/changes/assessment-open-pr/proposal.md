## Why

`/issue-to-pr` step 7 runs `.claude/skills/pr-artifact/assessment.py` on an open pull request, before the merge. The script builds its State line from `pr['mergedAt'][:10]`, which is null on an open pull request, so every run crashes with a `TypeError` and has to fall back on a patched copy (#17, found on #16).

## What Changes

- The Assessment's State line says `open` on an open pull request, and keeps today's `merged <date> by @<login> as <sha>` wording on a merged one.
- A test runs the script against a fake `gh` for both states.

## Capabilities

### New Capabilities
- `pr-artifacts`: the Assessment that `/pr-artifact` attaches to a pull request.

### Modified Capabilities

None.

## Impact

`.claude/skills/pr-artifact/assessment.py` and a new test beside it. No Java code and no build change.
