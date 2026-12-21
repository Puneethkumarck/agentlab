# From a change to a running agent

This page follows one change to a prompt of the Slack agent.

```mermaid
flowchart LR
  classDef person fill:#e5e7eb,stroke:#374151,color:#111
  classDef module fill:#bfdbfe,stroke:#1e3a8a,color:#111
  classDef pipe fill:#fde68a,stroke:#92400e,color:#111
  classDef external fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  DEV(["Agent developer<br/>[Person or coding agent]"]):::person
  subgraph REPO["agentlab [Repository: GitHub]"]
    BR["Branch"]:::module
    PR["Pull request"]:::module
    MAIN["main"]:::module
  end
  FAST["check: make fast<br/>[Pipeline: on every push]"]:::pipe
  CHECK["check: make check<br/>[Pipeline: on a pull request]"]:::pipe
  ALERT["ci-alert<br/>[Pipeline: after check on main]"]:::pipe
  NIGHT["eval<br/>[Pipeline: nightly, by hand]"]:::pipe
  LOCAL["Local stack<br/>[Environment: Docker Compose]"]:::module
  SLACK["Slack channels<br/>[External system]"]:::external
  DEV -- "Commits, eval results" --> BR
  BR -- "Pushed code" --> FAST
  BR -- "Proposed change" --> PR
  PR -- "Merged result to test" --> CHECK
  PR -- "Reviewed change" --> MAIN
  MAIN -- "Pushed code" --> FAST
  FAST -- "Result on main" --> ALERT
  ALERT -- "Red, or green again" --> SLACK
  MAIN -- "Research assistant" --> NIGHT
  NIGHT -- "Scores" --> SLACK
  MAIN -- "Built by hand with docker compose" --> LOCAL
```

| Drawn as | Means |
| --- | --- |
| Grey, rounded | Person |
| Blue | Part of the repository, or an environment |
| Yellow | Pipeline in GitHub Actions |
| Grey, dashed | External system |
| Arrow | What moves, and where to |

1. **Write the new prompt version** as a new file. New text gets a new version, so the version in a run's trace tells which text it used.
2. **Run the eval on your machine** and commit its results with the prompt. It costs money, so no pipeline does it for the Slack agent.
3. **Run `make fast`** while you work. A push runs it again in CI.
4. **Open a pull request.** CI runs `make check`, which needs no secret. A coding agent merges once `make check` has passed on its machine.
5. **On `main`, `make fast` runs once more.** When it fails, `ci-alert` says so in Slack, and again when it recovers.
6. **Start the new version by hand** with `docker compose up --build -d --wait`. There is no release, no image registry and no automatic deployment.

The nightly eval covers the research assistant only.
