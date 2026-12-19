## Context

- As its README at that version says, GitHub's MCP server 2.4.1 lists a workflow's runs and a run's jobs (`actions_list`), and `get_job_logs` returns one job's log with `tail_lines` from the end. It does not return job summaries. Artifacts come as a download link to a zip file.
- Every job log starts with about 30 lines about the runner and ends with one, and each line carries a 29-character timestamp. So no whole log fits in 2,000 characters, but the end of one does.
- `results.md` holds the numbers of a run and not its failed cases. Those are only log lines.

## Goals / Non-Goals

**Goals:** scores that can be read in under 2,000 characters from `eval.yml`'s latest run on `main`, also after a failed or stopped eval.

**Non-Goals:** older runs than GitHub keeps logs for; the reasons a case failed, which stay in the eval job's log; agent 2's eval, which does not run nightly.

## Decisions

**D1. A second job, `eval scores`.** It needs the eval job, always runs after it, and has one step that prints the text. Considered: committing a file (the issue rules it out), an issue comment (needs write access in a workflow that holds a paid key), and a check run (no allowed tool reads it).

**D2. The text travels as a job output.** The eval job's `Scores` step, which always runs, formats it. The second job therefore needs no checkout, secret or permission. It gets the text through an environment variable, never inside the command.

**D3. The second job has its own words for a missing text.** When the eval job is lost before its `Scores` step, the output is empty, and so it is when the script fails. The second job then says that there are no scores and how the eval job ended.

**D4. `eval_scores.py` shares the row reading of `eval_slack.py`.** Both judge a run from the same rows, so they cannot disagree. A loop without a new row did not finish.

**D5. The eval task writes `failed-cases.txt`** next to the loop's transcripts, one id a line, empty when all passed. It is removed at the start of a run, so a stopped run leaves none.

**D6. Long lists are cut.** At most 380 characters of ids a loop are named, then `and N more`, so the limit holds when the dataset or the ids grow. Today's 15 ids all fit.

## Risks / Trade-offs

- GitHub prints a step's environment before its output, so the text is in the log twice → a reader takes the end of the log; the README says how many lines.
- When GitHub does not start jobs at all (a billing block), there is no log to read. The run's conclusion still says it failed.
- The jobs themselves run only on GitHub, after the merge. The script, the step's shell and the workflow's shape are tested offline.
