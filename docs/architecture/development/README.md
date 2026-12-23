# Code and checks

**Answers:** who may depend on whom, and what stops a mistake? **For:** someone about to change code here.

```mermaid
flowchart TB
  classDef module fill:#bfdbfe,stroke:#1e3a8a,color:#111
  subgraph AG["Agents [Spring Boot services]"]
    RES["Research assistant<br/>[Module: agents/research]"]:::module
    NEWS["News desk<br/>[Module: agents/newsdesk]"]:::module
    REPO["Slack agent<br/>[Module: agents/repodesk]"]:::module
  end
  CORE["platform-core<br/>[Module: Java library]"]:::module
  SLACK["platform-slack<br/>[Module: Java library]"]:::module
  EVAL["platform-eval<br/>[Module: Java library]"]:::module
  TEST["platform-test<br/>[Module: Java library]"]:::module
  RES & NEWS & REPO -- "Runs on" --> CORE
  REPO & NEWS -- "Talks to Slack" --> SLACK
  EVAL -- "Prices, prompts, fences" --> CORE
  AG -. "Evals" .-> EVAL
  AG -. "Tests" .-> TEST
  CORE -. "Tests" .-> TEST
  EVAL -. "Tests" .-> TEST
  SLACK -. "Tests" .-> TEST
```

| Drawn as | Means |
| --- | --- |
| Blue | Gradle module |
| Solid arrow | Depends on, in production code |
| Dotted arrow | Depends on, in tests and evals only |

- **Production code of an agent depends on `platform-core`, and on `platform-slack` when the agent is in Slack.** The test and eval modules never ship.
- **Agents do not depend on each other.** What two of them need moves into the platform.
- **`platform-test` depends on none of our modules**, so every module can use it, `platform-core` included.

## Rules that a build enforces

| Rule | Checked by |
| --- | --- |
| The domain uses no Spring AI, no provider SDK, and only the `run` package of the platform | `AgentArchitectureRules`, through one `ArchitectureTest` per agent |
| The `run` package has no Spring in it | An ArchUnit rule |
| The eval harness, its judge and the Slack library name no agent | An ArchUnit rule |
| Model replies are read through `ModelReplies`, and tool lists are built through `AgentTools` | `AgentArchitectureRules` |
| Null safety, common bugs, and no comments outside a short list | NullAway, Error Prone and `noComments` |
| Tests have the agreed shape | `TestShapeTest`, one subclass per module |
| Tests see no provider key | The build removes the keys from every test |
| Only an agent that asks for `platform-slack` ships the Slack client | `slackOnlyThroughItsLibrary` |
| CI workflows hold no key | `noHardcodedKeysInWorkflows` |

## What runs when

| Command | Runs | When | Costs money |
| --- | --- | --- | --- |
| `make fast` | Format, static checks, unit and architecture tests, tests of the CI scripts | After every change | No |
| `make check` | `make fast`, integration and business tests, coverage of 80% of lines and 70% of branches | Before every merge | No |
| `:agents:<name>:eval` | The agent on the real model | When a prompt, model or tool changes; nightly for the research assistant | Yes, up to the dataset's cap |
| `:agents:<name>:recordModelReplies` | Saves real replies for the tests to replay | When a prompt, model or scenario changes | Yes |

What happens to a change after that: [From a change to a running agent](change-to-main.md).

## Where to find it

`settings.gradle` and the `build.gradle` files hold the modules, tasks and rules. The architecture rules are in `platform-test/src/main/java/com/agentlab/platform/test/architecture`. The modules are those of the [structure view](../context/README.md), all in one repository. Checkpoints have no module yet.
