# Proposal

## Why

The repo has no CI, so nothing checks a push or gates a pull request, and `/issue-to-pr` skips its red-main check. Issue #2 (parent #1, day-1 spec, "CI") adds the gates before any platform code lands, so every later issue is checked the same way.

## What Changes

- Add one GitHub Actions workflow, `.github/workflows/check.yml`, named `check`.
- It runs the fast gate (`make fast`) on every push to any branch.
- It runs the full gate (`make check`) on every pull request against `main`.
- It reads no secret, and `ANTHROPIC_API_KEY` is unset in every job; a step fails the job if the key is present.
- `docs/agents/harness.md`: the "CI on main" line names the command that reads the workflow's result on `main`, and the "CI on pull requests" line says pull requests are gated by it.

## Capabilities

### New Capabilities
- `ci-gates`: how and when CI runs the project's fast and full gates, without secrets, and how the work loop reads its result.

### Modified Capabilities

None.

## Impact

- New file `.github/workflows/check.yml`; edits to two lines of `docs/agents/harness.md`.
- `build.gradle`: a root `fast` task, so `make fast` also checks the formatting of root files (`*.gradle`, `*.md`, `*.yml`) and that no CI workflow references a secret; and the formatting fix to `build.gradle` that this check requires. No Java code changes. Uses public actions (`actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`) and the runner's Docker for integration tests.
- Once merged, `/issue-to-pr` step 1 reads `main`'s CI result and step 8 waits for pull request checks.
