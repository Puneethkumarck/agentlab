## 1. Platform

- [x] 1.1 Test first: `AgentGuardrailsAutoConfigurationTest` (default order and timeout, agent guard at both stages, agent `Guardrails` replacing the platform's, timeout check)
- [x] 1.2 `AgentGuardProperties`, `AgentGuardrailsAutoConfiguration`, imports entry

## 2. Research

- [x] 2.1 Delete `GuardrailsConfiguration`, `ResearchProperties.Guard` and its tests, `research.guard` in `application.yml`; fixtures
- [x] 2.2 Run `GuardrailsBusinessTest`, `PromptInjectionBusinessTest` and `make fast`

## 3. Docs

- [x] 3.1 `ERRORS.md`, README and `THREAT-MODEL.md` name `agentlab.guard.timeout`; platform-core module description

## 4. Found while applying

- [x] 4.1 `FrameworkLoopResearchAdapter` used `toolCallbacks(...)`, deprecated for removal in Spring AI 2.1 (left by #49); back to `tools(Object...)`, which takes callbacks and is not deprecated
