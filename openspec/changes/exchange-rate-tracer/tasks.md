# Tasks

## 1. Day-0 proof and platform types

- [ ] 1.1 `platform-test`: `ScriptedChatModel` test-first (two turns in order, prompts recorded, script exhausted); verify with `./gradlew :platform-test:test`
- [ ] 1.2 Kept test proving the framework loop ends on a `returnDirect` `final_answer`: two scripted turns, exactly two model calls, typed final answer captured; verify with `./gradlew :platform-test:test`
- [ ] 1.3 `platform-core`: `RunId`, `RunOutcome`, and `PromptRegistry` with known and unknown prompt tests; verify with `./gradlew :platform-core:test`
- [ ] 1.4 `platform-test`: `SharedWireMock` and `AnthropicStubs` test-first (successive responses, request bodies read back); verify with `./gradlew :platform-test:test`

## 2. Research domain

- [ ] 2.1 Records, `ResearchEngine` port, `ResearchService`, `RunSources`; unit tests; verify with `./gradlew :agents:research:test`
- [ ] 2.2 Exchange-rate tool logic: currency pair, conversion, lookup through the `ExchangeRateProvider` port, unknown currency; unit tests first
- [ ] 2.3 Report validation: at least one citation, every citation resolves; unit tests first

## 3. Research infrastructure and API

- [ ] 3.1 Build: `businessTest` suite in the root build, in `check`, excluded by `PRODUCTION_CLASSES`; verify `./gradlew :agents:research:businessTest` runs
- [ ] 3.2 Business test and request-shape test written first: WireMock Anthropic conversation and Frankfurter response, 200 Answered with run ID and cited report, request bodies checked, prompt version logged
- [ ] 3.3 Frankfurter adapter with timeout; integration test against WireMock
- [ ] 3.4 `exchange_rate` and `final_answer` tools, model options, framework-loop adapter, system prompt `research-system` v1; adapter test with `ScriptedChatModel` covering answered, no final answer and invalid citation
- [ ] 3.5 Controller `POST /v1/questions`, `ErrorCodes`, config properties; integration test with MockMvc
- [ ] 3.6 `CHAT_MODEL` selection: context tests for default Anthropic and `ollama`
- [ ] 3.7 Run the business test and integration test classes written above, then `make fast`
