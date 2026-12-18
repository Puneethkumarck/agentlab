## 1. Sorted tool names

- [x] 1.1 Unit tests: a provider giving `search, page` plus callbacks `answer, page` yields "Use only these tools: answer, page, search.", and the same tools given in reverse order yield the same text; then sort in `UnknownToolResolver`; verify: `UnknownToolResolverTest` and `ToolErrorAutoConfigurationTest` pass
- [x] 1.2 Update `WikipediaQuestionBusinessTest`'s expected fix; verify: it passes 10 runs in a row under `businessTest` and under `businessTestHandWrittenLoop`; `make fast` passes
