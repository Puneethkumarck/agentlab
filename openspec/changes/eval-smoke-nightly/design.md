## Context

PR #57 built the eval smoke on the owner's pull requests. The owner then chose a nightly run with a manual button instead (#15, 2026-12-18).

## Decisions

- **Guard by repository and branch.** A `schedule` run carries no pull request, so the old owner condition would skip every night. The job runs when `github.repository` is this repository and `github.ref` is `refs/heads/main`. Only users with write access can start `workflow_dispatch`. The guard skips a manual run of this file on another branch, and a fork. It cannot stop a branch whose own copy of `eval.yml` drops the guard: write access is what protects the key there, and in this private, one-owner repository that is the owner and their agents. A `main`-only environment secret would enforce it outside the file; the owner can add one later.
- **Concurrency on the job.** A run the guard skips never takes the slot from a run on `main`.
- **03:17 UTC.** GitHub delays or drops scheduled runs at the top of the hour.
- **Queue, don't cancel.** A run that is cancelled has already spent money, so a second run waits (`cancel-in-progress: false`).
- **Smoke tier, nightly trigger.** This is AG-E8's smoke tier (seed cases, one run each, raw pass rate) on a nightly trigger, not the standard's nightly tier (50+ labelled cases, three runs, interval-gated), which stays a later ticket.

## Risks

- The first scheduled run happens only after merge; the owner can start one by hand at once.
- A red nightly blocks nothing; the owner sees it in the Actions tab and GitHub's failure email.
