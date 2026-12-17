# Tasks

## 1. Workflow

- [x] 1.1 Add `.github/workflows/check.yml` named `check`: `push` (all branches) runs a `fast` job with `make fast`; `pull_request` to `main` runs a `check` job with `make check`; `permissions: contents: read`; Temurin 25 and `setup-gradle`; verify with `./gradlew spotlessCheck` and by parsing the YAML
- [x] 1.2 Add a first step in each job that fails when `ANTHROPIC_API_KEY` is non-empty, and verify `grep -n 'secrets\.' .github/workflows/check.yml` prints nothing
- [x] 1.3 Push the branch and verify the push run of `fast` is green, and that `gh run list --workflow check --commit "$(git rev-parse HEAD)" --json databaseId,status,conclusion,attempt` returns it

- [x] 1.4 Add a root `fast` task running the root `spotlessCheck` and a `noSecretsInWorkflows` task; verify `make fast` fails on a `secrets.` reference in a workflow and on a badly formatted root `.md`, and passes on the clean tree

## 2. Harness

- [x] 2.1 Update the "CI on main" and "CI on pull requests" lines in `docs/agents/harness.md` to describe the `check` workflow and its commands; verify with `make fast` and `./gradlew spotlessCheck`

## Workflow follow-up

- The first pull request run of `check` going green is proven when the pull request is merged (`/issue-to-pr` step 8).
