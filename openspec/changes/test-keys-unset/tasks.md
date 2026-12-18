## 1. Keys unset in every Test task

- [ ] 1.1 Unit test first, `ProviderKeysUnsetTest` in `platform-core`: `System.getenv` is `null` for the three keys; it fails with the keys exported while the build blanks them
- [ ] 1.2 Integration test `ProviderKeysUnsetIntegrationTest` in `agents/research`, same assertion in the `integrationTest` task
- [ ] 1.3 Root `build.gradle`: remove the three keys from every `Test` task's environment instead of blanking them; both tests pass with the keys exported
- [ ] 1.4 Show red: without `spring.ai.model.decision: none`, `HealthIntegrationTest` fails on `openAiDecisionModel`; restored, it passes; run the other startup integration tests (`OllamaStartupIntegrationTest`, `NvidiaProfileOnClaudeIntegrationTest`, `NvidiaProviderIntegrationTest`)

## 2. Docs

- [ ] 2.1 Delete the `check pending: #42` part of the #13 learnings entry, keep its other facts, and say "removes" where learnings say the build blanks keys
- [ ] 2.2 Update the "Not covered" note in `docs/upstream/spring-ai-openai-decision-model-on-by-default.md`
- [ ] 2.3 Open a `ready-for-human` issue to reword AG-X1 ("blanks API keys" to "removes API keys")
- [ ] 2.4 Run `make fast`
