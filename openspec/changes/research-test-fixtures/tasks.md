## 1. Unit tests

- [ ] 1.1 `LoopAdapterTest` base; move `FrameworkLoopResearchAdapterTest` and `HandWrittenLoopResearchAdapterTest` onto it; verify: both pass
- [ ] 1.2 Move `RepairingToolCallingManagerTest`, `FinalAnswerReminderAdvisorTest`, `ModelOptionsFactoryTest`, `ResearchEngineConfigurationTest`, `ToolErrorConfigurationTest`, `WeatherLookupTest`, `SeedDatasetTest` helpers to fixtures; verify: those classes pass

## 2. Integration and business tests

- [ ] 2.1 Chat-endpoint stub and count fixtures; move `NvidiaProviderIntegrationTest` and `OllamaResilienceIntegrationTest`; verify: both run by name and pass
- [ ] 2.2 `BusinessTest` gains `ask`, `exchange`, `lastToolResult`, `toolResult`; fixtures and `TestUtils` take the rest; move every business test; verify: `businessTest` and `businessTestHandWrittenLoop` pass for the changed classes

## 3. Gate

- [ ] 3.1 `make fast` passes twice with a clean tree; every module's freeze store holds only its rule key
