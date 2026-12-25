## 1. Cache the conversation

- [ ] 1.1 `ModelOptionsFactory` asks for the conversation strategy with tool results: `ModelOptionsFactoryTest` and `DefaultChatModelIntegrationTest` expect it, and other providers still get none
- [ ] 1.2 The marks and the growing conversation on the wire, over several steps, after a reminder and on the fallback model: `PromptCachingBusinessTest` passes under both loops
- [ ] 1.3 The token budget counts cached tokens: a test in `RunLimitsBusinessTest` passes under both loops, and `RunObservabilityBusinessTest` still shows the cost

## 2. Documents

- [ ] 2.1 The agent's README says what is cached now, and no drawing is left untrue: read against the spec
