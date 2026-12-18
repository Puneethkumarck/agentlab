## 1. Platform

- [x] 1.1 Test first: `ToolErrorCodesTest` (codes from a prefix, number and prefix checks), moved from research and extended
- [x] 1.2 Test first: `ToolErrorProcessorTest` with rules made of test exceptions (match, first match wins, masking, unmatched gives 107)
- [x] 1.3 Test first: `UnknownToolResolverTest` listing provider and callback beans in order, without duplicates; blank name
- [x] 1.4 Test first: `ToolErrorAutoConfigurationTest` (wiring with codes, none without, back-off for each bean)
- [x] 1.5 `ToolError`, `ToolErrorCodes`, `ToolErrorRule`, `ToolErrorRules`, `ToolErrorProcessor`, `UnknownToolResolver`, `ToolErrorAutoConfiguration` and its imports entry

## 2. Research

- [x] 2.1 `ResearchTools` (a `ToolCallbackProvider` in fixed order) used by both loop adapters and their tests
- [x] 2.2 `ResearchToolErrors` (prefix `RES`, code 108) and `ToolErrorConfiguration` (codes bean, research's rules); `RepairingToolCallingManager` uses code 108 from it
- [x] 2.3 Delete research's `ToolError`, `ToolErrorCodes`, `ToolErrorProcessor`, `UnknownToolResolver` and their tests; a research test keeps its rules' codes and fixes (the old `ToolErrorProcessorTest` cases against the configured processor); business tests change only their import
- [x] 2.4 Run research's tool-error business tests (`WikipediaQuestionBusinessTest`, `WeatherQuestionBusinessTest`, `NotFoundAndRepairBusinessTest`, `EmptyReplyBusinessTest`) and `make fast`

## 3. Docs

- [x] 3.1 `application.yml` comment, `platform-core/CONTEXT.md` (tool error glossary), platform-core module description

## 4. Added while applying

- [x] 4.1 `ToolErrorsDocumentedTest`: the tool codes research sends and those `ERRORS.md` lists are the same set (fails when one is deleted from `ERRORS.md`); `ERRORS.md` declared as an input of research's test task

## 5. Review fixes

- [x] 5.1 Test first: startup fails when fallback resolution is off or no tool bean is registered
- [x] 5.2 Back-off tested for each bean on its own; glossary entry under Running an agent; `THREAT-MODEL.md` names the moved masking tests
