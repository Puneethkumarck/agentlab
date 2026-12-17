# Tasks

## 1. Shared rules in platform-test

- [x] 1.1 Add Spring AI and the Anthropic starter to `platform-test`'s test classpath; write the first negative test (domain imports `ChatClient` fails the Spring AI rule) and verify it runs red, then green, with `./gradlew :platform-test:test`
- [x] 1.2 Negative and positive tests, then the rules, for the Spring AI/provider-SDK ban in domain and application, and for the domain using only `com.agentlab.platform.run`; verify with `./gradlew :platform-test:test`
- [x] 1.3 Negative and positive tests, then the rule, for the Spring-free `run` package; verify with `./gradlew :platform-test:test`
- [x] 1.4 Negative and positive tests, then the rules, for the hexagonal layers, the framework-free domain, Spring only for wiring and transactions, entities, controllers and adapters in place, and the general coding rules; verify with `./gradlew :platform-test:test`
- [x] 1.5 Add the abstract `AgentArchitectureTest` running every agent rule for a base package, with a test showing it passes on a module with no classes; verify with `./gradlew :platform-test:test`

## 2. Adopt the rules

- [x] 2.1 `agents/research`: add `ArchitectureTest` extending `AgentArchitectureTest` for `com.agentlab.research`; verify `./gradlew :agents:research:test` runs it
- [x] 2.2 `platform-core`: add a unit test checking the run-package rule against `com.agentlab.platform.run`; verify `./gradlew :platform-core:test` runs it
- [x] 2.3 Verify `make fast` is green
