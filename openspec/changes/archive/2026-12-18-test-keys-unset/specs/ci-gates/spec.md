## ADDED Requirements

### Requirement: Tests run with provider keys unset
Every Gradle `Test` task SHALL remove `ANTHROPIC_API_KEY`, `OPENAI_API_KEY` and `NVIDIA_API_KEY` from the test JVM's environment, whatever the shell that starts the build holds, so no test reads a real key and the Spring context starts as it does in production with no key set.

#### Scenario: Keys exported in the shell do not reach a test
- **WHEN** the build runs with all three keys exported in the shell
- **THEN** `System.getenv` returns `null` for each of them inside a unit test and inside an integration test

#### Scenario: A startup failure that only an unset key causes fails a test
- **WHEN** `spring.ai.model.decision: none` is removed from the research service's `application.yml`
- **THEN** `HealthIntegrationTest` fails because `openAiDecisionModel` cannot be created without an OpenAI credential

#### Scenario: The decision model switch restored
- **WHEN** `spring.ai.model.decision: none` is in `application.yml`
- **THEN** `HealthIntegrationTest` passes
