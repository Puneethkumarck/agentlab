# Design

## Context

#142 built the path from a mention to a checked answer (its design is in the archive). This change adds tools to it. Facts below come from calls to server 2.4.1 on 2026-12-19, with the token that reads this repository only.

- `search_issues` and `search_pull_requests` take `owner` and `repo`, but a `repo:` in the query wins: both returned another repository's items.
- `issue_read` follows GitHub's redirect for a moved issue, by GitHub's docs, so its answer can lie in another repository. Not tried.
- `get_sub_issues` of one issue gave 217,000 characters. A search item repeats about 1,200 characters of addresses for every person.
- `list_issues` gives no address, and pages with a cursor. The others page by number.
- A run holds its whole commit message. Jobs list every step.
- `pull_request_read` with `get_check_runs` answers 403 for a fine-grained token.
- A job that never started has `conclusion: failure` and no steps. Its log is an error with `HTTP 404`; with `failed_only` the error stands beside the job's name in a normal result. Nothing says why it did not start.
- `get_job_logs` counts lines from the end. Each line starts with a 29-character time.
- `actions_get` can give a temporary download address for an artifact or a log.

## Goals / Non-Goals

**Goals:** live status from GitHub, held to one repository in code; a stand-in project later tickets reuse.

**Non-Goals:** thread context (#144), a reply per cause of failure (#145), evals (#147), recorded replies (#154), a diff or a file from a pull request's branch.

## Decisions

**D1. Nine GitHub tools, not ten.** With `final_answer` that makes ten, the most AG-T2 allows in one model call. The tool left out is `actions_get`. Listing the jobs of a run, by the run's ID, gives the run's workflow, branch, commit and the result of each job, so a run can still be read. It also keeps the tool that hands out temporary addresses off the server.

**D2. Methods are an allowlist too.** Several tools take a `method`. The model sees, and the domain accepts, only: `issue_read` `get`, `get_comments`; `pull_request_read` `get`, `get_files`, `get_reviews`, `get_comments`; `actions_list` `list_workflow_runs`, `list_workflow_jobs`. A diff is left out because the agent answers from `main`.

**D3. Arguments are checked in the domain and the call is rebuilt,** as in #142. A number is positive. A workflow is a file name or an ID, so it cannot hold a path. A job's log is read only when the job was listed in this run, so the link comes from a real list (AG-T4); the failed jobs of a run are read by the run's ID. Page sizes, sort order and the number of log lines are set by code.

**D4a. The definitions' text is narrowed too.** Lines of a description that name only dropped methods go, and so does a parameter only they use; otherwise the model would spend steps on refusals.

**D4. Each result is cut down to named fields by the adapter.** The fields that answer status questions stay; people become their login, labels their name. Anything not named is dropped, commit messages and addresses included. An item whose address lies in another repository is dropped.

**D5. Every item is a source.** An issue, a pull request, a run or a job gets a number as soon as it is in a result the model sees, also from a list or a search: unlike a code search, these carry the item's state as it is now. Comments, files and reviews cite their issue or pull request. Code builds each link from the number or the ID.

**D6. State is spelled out.** A pull request always has `merged: true` or `false`, since a closed one may not have been merged. The prompt says that an open issue, an unmerged pull request and a plan are not done.

**D7. A missing log is a result, not an error.** The item keeps its job and link and says that GitHub has no log and that the reason cannot be seen. The prompt forbids blaming the code then.

**D8. Cutting.** A page holds 20 short items, or 5 comments, so that it normally fits. Long texts on a page are shortened to a fair share, so every comment is seen. When a page still does not fit, whole items are left off its end and the note names them, because the next page starts after them. A log keeps its end, where the scores and most failures are; lines lose their time prefix and colour codes. Several logs share the cap. The rules are in the domain (`ShownPage`, `CappedText`).

**D9. The cap falls to 10,000 characters.** The new definitions are sent on every step. The system prompt and the ten definitions are 12,000 characters, about 4,000 tokens a step and 40,000 a run. The 160,000 left, sent 45 times, are about 3,500 tokens for each result. Lists full of dates and numbers take more tokens per character than prose, so the cap is 10,000 characters.

**D10. The date goes into the question's prompt,** in UTC, so "today" works and the cached system prompt stays the same. The place of the eval's scores is a setting (workflow file and job name), since the repository is one.

**Threat note.** Issues and comments can be written by others, which makes injected text likelier than in files. The limits of #142 hold: calls go to GitHub for one repository, links only to what was read. #145 tests attacks.

## Risks / Trade-offs

- [A failure far from the end of a log is cut away] → the note says so, and the failed step's name is in the job.
- [A list longer than a page needs more steps] → the total is in every result.
- [The scores job has never run on GitHub (#165)] → the stand-in prints what the workflow's script prints.
