## Context

`build.gradle` configures every `Test` task with `environment 'X_API_KEY', ''`. Gradle's `Test` task inherits the build's environment, and its `environment` map is mutable, so a key can be removed from it.

## Goals / Non-Goals

**Goals:** tests see no provider key at all; a regression back to blanking or forwarding fails a gate.

**Non-Goals:** changing `application.yml` placeholders (`${ANTHROPIC_API_KEY:}` still resolves to `""` when unset, which is production's behaviour too); the paid `eval` task, a `JavaExec` that reads the key on purpose.

## Decisions

- Remove with `environment.keySet().removeAll([...])` in the root `tasks.withType(Test).configureEach` block. Rejected: `environment = [:]`, which would also drop `PATH`, `HOME` and Docker settings Testcontainers needs.
- Guard tests read `System.getenv` for the three names: `ProviderKeysUnsetTest` in `platform-core` (`test`, in the fast gate) and `ProviderKeysUnsetIntegrationTest` in `agents/research` (`integrationTest`, the task that starts the context). Each is run with the keys exported in the shell to show it would catch a leak.
- Gradle does not treat a `Test` task's environment as an input, so reverting the removal left the guard tests up to date and green (code review). Each `Test` task declares the names of the provider keys still in its environment (never their values) as the input `providerKeysInEnvironment`, so any change reruns it.
- CI exports no key, so a deleted removal would pass there. `make fast` and `make check` export decoy keys (`decoy-not-a-key`), so the guard tests fail on blanking or forwarding wherever the gate runs. A decoy reaches no paid API; the `eval` task is in neither gate.
- The red run without `decision: none` is evidence for the pull request, not a kept test: a test cannot remove a line from the production `application.yml`, and the existing bean-absence assertions already pin the switch.

## Risks / Trade-offs

- A new starter that needs a key to build its client fails tests now instead of in a container. That is the point; set its `spring.ai.model.*` switch to `none` or give the test a dummy key through `@TestPropertySource`.
