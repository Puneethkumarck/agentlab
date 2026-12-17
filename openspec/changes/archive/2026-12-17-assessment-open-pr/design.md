## Context

`assessment.py` is a top-level script with one `gh pr view` call. The pull request's state comes from that call's `mergedAt`, `mergedBy` and `mergeCommit` fields.

## Goals / Non-Goals

**Goals:** the script works on an open pull request; the merged wording is unchanged.

**Non-Goals:** restructuring the script, or wiring a Python test into `make fast`. The CI image has no Pillow, and the Gradle gates stay Java-only.

## Decisions

- **Test through a fake `gh`.** The test puts a stub `gh` script first on `PATH` that prints a canned `gh pr view` JSON, runs `assessment.py` in a subprocess, and reads the State line from the written Markdown. This avoids refactoring a script that runs its work at import.
- **Run with `python3 -m unittest`** from the skill folder. It needs Pillow, like the script.

## Risks / Trade-offs

- [The test is not in a gate, so it can rot] → the skill's own runs exercise the script on every pull request, and the test documents the open and merged cases for anyone changing it.
