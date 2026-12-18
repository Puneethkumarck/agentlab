## Context

`:agents:research:eval` (#14) is a `JavaExec` that runs `seed.yaml` through `EvalRunner`, writes `results.md` and applies `PassRateGate`; it is skipped without `ANTHROPIC_API_KEY`. The `check` workflow reads no secret and fails a job that sees the key (ci-gates). Since #42, `make fast` and `make check` export decoy keys.

## Goals / Non-Goals

**Goals:** a regression on the gated row fails a check on the owner's pull requests, and no one else's pull request spends the owner's money. A runaway eval run cannot spend more than its cap.

**Non-Goals:** a nightly tier (AG-E12, out of agent 1's subset), an Ollama or NVIDIA row, committing results from CI, and a monthly spend alert (AG-O6).

## Decisions

- **A separate `eval.yml`, not a job in `check.yml`.** This keeps the `check` workflow secret-free and the `--workflow check` read of `main` unchanged.
- **Owner gating with `github.event.pull_request.user.login == github.repository_owner && github.event.pull_request.head.repo.full_name == github.repository`.** `pull_request` withholds secrets from forks anyway. The condition also keeps a collaborator's branch from spending the key. `pull_request_target` would run the pull request's code with secrets, so it is never used.
- **The secret goes in `env` on each eval step, not on the job,** so checkout and setup steps never see it. A first step fails the job if the secret is empty, instead of letting Gradle skip the task and pass.
- **The job calls `./gradlew :agents:research:eval` directly.** `make` now exports decoy keys, and the task never goes through `make`.
- **The hand-written step uses `if: ${{ !cancelled() }}` and `continue-on-error: true`,** so it reports without deciding the job. The framework step has neither.
- **The cap lives in the dataset (`spend-cap-usd`), enforced by `EvalRunner`.** It sits beside the threshold, so each agent sets its own, and the runner is the one place that sees every case's cost. Crossing the cap throws `SpendCapExceededException` (platform-eval) from `run`. No report exists then, so neither the gate nor `ResultsTable` can turn a partial run into a row. The check runs after each case, because the cost is only known once the case has run, so the overshoot is at most one case. That case is bounded by the agent's own run budget (AG-L1).
- **The job's other protections:** `timeout-minutes: 20` (a normal run takes about 2 minutes), and `concurrency` on the pull request with `cancel-in-progress`.
- **`noSecretsInWorkflows` gets an allow-list:** `eval.yml` may name `secrets.ANTHROPIC_API_KEY` and nothing else, and every other workflow may name no secret. Every other secret, and any secret in `check.yml`, still fails `make fast`.
- **`EvalWorkflowTest` in research's unit tests parses `eval.yml`,** as `LocalStackComposeTest` parses `compose.yaml`. The workflow file is declared as an input of research's `test` task, so a change to it reruns the test.

## Risks / Trade-offs

- **The first run of `eval.yml` is on #15's own pull request.** The local gate cannot run it, so that run is read once as the evidence. Later `/issue-to-pr` merges rely on the local gate, at the owner's decision (2026-12-18), and the smoke result is advisory for them.
- **Live Wikipedia and rates can change.** A flaky case shows as a failed eval job, not a red `main`.
