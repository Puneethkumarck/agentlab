## 1. Sorted tool names

- [x] 1.1 Unit test: a provider giving `search, page, answer` yields "Use only these tools: answer, page, search."; then sort in `UnknownToolResolver`; verify: `UnknownToolResolverTest` and `ToolErrorAutoConfigurationTest` pass
- [x] 1.2 Update `WikipediaQuestionBusinessTest`'s expected fix; verify: it passes under `businessTest` and `businessTestHandWrittenLoop`
