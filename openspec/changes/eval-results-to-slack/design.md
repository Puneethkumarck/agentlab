# Design

## Decisions

### D1. The step runs whatever happened before it
It has `if: always()`, so it also reports a failed key check and a job that timed out. The checkout gets the same condition, since the script is not there without it. The hand-written loop now needs a passed key check, or it would start a build for nothing. The step has `continue-on-error`, and the script exits 0 in every case, so neither can change the job's result.

### D2. The rows come from this job's diff
The script reads the same `git diff` of `results.md` as the job summary. The job first clears the committed rows from the index, so an unchanged row still counts as new, and a committed row never appears in the diff. A missing row is reported by the loop's name.

### D3. The gate is the step's outcome
The gated step's `outcome` goes to the script beside the rows. "Passed" needs both a successful step and a row; a failed step with a row is "failed"; no row is "no result"; a row from a step that was cancelled is "stopped".

### D4. Python, like the artifact scripts
Standard library only. Its tests replace the network call. `make fast` runs them through a Gradle task, so a broken message fails a gate and not the night's report. The root `check` now depends on `fast`: it ran neither this task nor the hardcoded-key check before, although the harness says it does. The pull request artifact script's `slack.py` reads a file on the owner's machine and posts a title and a link; sharing its few lines would tie a CI workflow to a skill folder.

### D5. The webhook is never printed
Only the posting step's environment holds it. A failure prints the HTTP status or the exception's type, never its text, which may hold the URL.

## Risks / Trade-offs

- [The step cannot be tried in GitHub before the merge: the workflow runs on `main` only] → the tests pin the step, and its command line was tried by hand with a changed `results.md`.
