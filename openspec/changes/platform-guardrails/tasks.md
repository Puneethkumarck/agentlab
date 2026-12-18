## 1. Platform

- [ ] 1.1 Test first: `AgentGuardrailsAutoConfigurationTest` (default order and timeout, agent guard at both stages, agent `Guardrails` replacing the platform's, timeout check)
- [ ] 1.2 `AgentGuardProperties`, `AgentGuardrailsAutoConfiguration`, imports entry

## 2. Research

- [ ] 2.1 Delete `GuardrailsConfiguration`, `ResearchProperties.Guard` and its tests, `research.guard` in `application.yml`; fixtures
- [ ] 2.2 Run `GuardrailsBusinessTest`, `PromptInjectionBusinessTest` and `make fast`

## 3. Docs

- [ ] 3.1 `ERRORS.md`, README and `THREAT-MODEL.md` name `agentlab.guard.timeout`; platform-core module description
