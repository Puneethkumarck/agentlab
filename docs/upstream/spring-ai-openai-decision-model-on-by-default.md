# Spring AI 2.1 OpenAI starter: the decision model is on by default and fails startup without an OpenAI key

## Summary

Adding `spring-ai-starter-model-openai` to an application that selects another chat provider (`spring.ai.model.chat=anthropic` or `ollama`) makes the application fail at startup when no OpenAI key is set. `OpenAiDecisionAutoConfiguration` is enabled when `spring.ai.model.decision` is missing, and building its `OpenAIClient` throws when no credential is configured. Unlike the chat, embedding and other model types, the decision model is not mentioned in the usual list of `spring.ai.model.*` switches an application sets to `none`, so it is easy to miss.

## Versions

| Component | Version |
| --- | --- |
| Spring AI (`spring-ai-autoconfigure-model-openai`, `spring-ai-openai`) | 2.1.0 |
| OpenAI Java SDK (`openai-java-core`) | 4.101.0 |
| Spring Boot | 4.2.0 |
| Java | 25 |
| Call path | application startup (no model call) |

## What the input is

No request is made. The input is configuration: the OpenAI starter on the classpath, `spring.ai.model.chat` set to a non-OpenAI provider, and no `spring.ai.openai.api-key` and no `OPENAI_API_KEY` environment variable.

## What the library does with it

`org.springframework.ai.model.openai.autoconfigure.OpenAiDecisionAutoConfiguration` carries `@ConditionalOnProperty(name = "spring.ai.model.decision", havingValue = "openai", matchIfMissing = true)` (read from the 2.1.0 bytecode). Its `openAiDecisionModel(...)` bean method builds an `OpenAIClient` through `OpenAiAutoConfigurationUtil`, which throws `IllegalStateException: At least one credential source must be specified: credential (apiKey), workloadIdentity, or adminApiKey`.

| | Expected | Actual |
| --- | --- | --- |
| Chat provider is Anthropic or Ollama, no OpenAI key | application starts; no OpenAI bean | `BeanCreationException` for `openAiDecisionModel`; startup fails |
| `OPENAI_API_KEY=""` (empty string) | same as unset | application starts, with an `OpenAiDecisionModel` bean holding an empty key |

The second row is why a test suite that blanks keys to `""` (a common way to keep real keys out of tests) does not see the failure.

## How to reproduce

A Spring Boot 4.2 application with `spring-ai-starter-model-openai` and `spring-ai-starter-model-anthropic`, `spring.ai.model.chat=anthropic`, `spring.ai.anthropic.api-key=x`, started with `OPENAI_API_KEY` unset.

## Impact

An application that keeps the OpenAI starter for an optional OpenAI-compatible provider cannot start on any other provider without an OpenAI key, and the failure appears only in a deployed or containerised environment, not in tests that set keys to empty strings.

## Suggested fix

Make the decision auto-configuration opt-in (`matchIfMissing = false`), as a newer model type, or make it conditional on the OpenAI chat model being selected. At least, list `spring.ai.model.decision` next to the other `spring.ai.model.*` switches in the reference docs.

## Workaround in use

`platform-core`'s model defaults (`com/agentlab/platform/model/model-defaults.yml`, added below every agent's own config since #48) set `spring.ai.model.decision: none`; `AgentModelAutoConfigurationIntegrationTest` starts an agent that sets only its model IDs and prices, with the OpenAI starter and no key, and fails without that line. Integration tests (`HealthIntegrationTest`, `OllamaStartupIntegrationTest`, `NvidiaProfileOnClaudeIntegrationTest`) assert that no bean from `org.springframework.ai.openai`, `org.springframework.ai.model.openai` or `com.openai` exists unless the OpenAI-compatible provider is selected.

## Not covered

Since #42 the tests run with the provider keys removed from their environment, not blanked, so removing `spring.ai.model.decision: none` fails `HealthIntegrationTest` at startup. Other OpenAI auto-configurations (image, audio, moderation, embedding) were not checked for the same default beyond the ones this application already sets to `none`.
