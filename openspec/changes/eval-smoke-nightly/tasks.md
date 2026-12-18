## 1. Workflow

- [x] 1.1 `EvalWorkflowTest` pins the `schedule` and `workflow_dispatch` triggers, the repository and branch guard, and the queueing concurrency group
- [x] 1.2 `eval.yml` runs nightly at 03:17 UTC and on a manual run, only on this repository's `main`

## 2. Docs

- [x] 2.1 README: the nightly smoke section, its cost, and the rule subset row
- [x] 2.2 `harness.md`: the Eval smoke line describes the nightly and manual run
- [x] 2.3 `build.gradle`: the `noSecretsInWorkflows` comment names the nightly job
