## Context

PR #57 built the eval smoke on the owner's pull requests. The owner then chose a nightly run with a manual button instead (#15, 2026-12-18).

## Decisions

- **Guard by repository and branch.** A `schedule` run carries no pull request, so the old owner condition would skip every night. The job runs when `github.repository` is this repository and `github.ref` is `refs/heads/main`. Only users with write access can start `workflow_dispatch`, and the branch guard stops a manual run on a branch's edited workflow from reaching the key. Forks have their schedules disabled, and the repository guard covers a fork that turns them on.
- **03:17 UTC.** GitHub delays or drops scheduled runs at the top of the hour.
- **Queue, don't cancel.** A run that is cancelled has already spent money, so a second run waits (`cancel-in-progress: false`).
- **Smoke tier, nightly trigger.** This is AG-E8's smoke tier (seed cases, one run each, raw pass rate) on a nightly trigger, not the standard's nightly tier (50+ labelled cases, three runs, interval-gated), which stays a later ticket.

## Risks

- The first scheduled run happens only after merge; the owner can start one by hand at once.
- A red nightly blocks nothing; the owner sees it in the Actions tab and GitHub's failure email.
