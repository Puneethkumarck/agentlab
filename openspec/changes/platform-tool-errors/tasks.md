## 1. Platform

- [ ] 1.1 Test first: `ToolErrorCodesTest` (codes from a prefix, number and prefix checks), moved from research and extended
- [ ] 1.2 Test first: `ToolErrorProcessorTest` with rules made of test exceptions (match, first match wins, masking, unmatched gives 107)
- [ ] 1.3 Test first: `UnknownToolResolverTest` listing provider and callback beans in order, without duplicates; blank name
- [ ] 1.4 Test first: `ToolErrorAutoConfigurationTest` (wiring with codes, none without, back-off for each bean)
- [ ] 1.5 `ToolError`, `ToolErrorCodes`, `ToolErrorRule`, `ToolErrorRules`, `ToolErrorProcessor`, `UnknownToolResolver`, `ToolErrorAutoConfiguration` and its imports entry

## 2. Research

- [ ] 2.1 `ResearchTools` (a `ToolCallbackProvider` in fixed order) used by both loop adapters and their tests
- [ ] 2.2 `ResearchToolErrors` (prefix `RES`, code 108) and `ToolErrorConfiguration` (codes bean, research's rules); `RepairingToolCallingManager` uses code 108 from it
- [ ] 2.3 Delete research's `ToolError`, `ToolErrorCodes`, `ToolErrorProcessor`, `UnknownToolResolver` and their tests; a research test keeps its rules' codes and fixes (the old `ToolErrorProcessorTest` cases against the configured processor); business tests change only their import
- [ ] 2.4 Run research's tool-error business tests (`WikipediaQuestionBusinessTest`, `WeatherQuestionBusinessTest`, `NotFoundAndRepairBusinessTest`, `EmptyReplyBusinessTest`) and `make fast`

## 3. Docs

- [ ] 3.1 `application.yml` comment, `platform-core/CONTEXT.md` (tool error glossary), platform-core module description
