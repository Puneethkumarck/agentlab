## Why

The unknown-tool reply lists the agent's tools in the order Spring AI's `MethodToolCallbackProvider` gives them. For a class with several `@Tool` methods, that order comes from reflection, which the JVM does not fix. So research's Wikipedia tools come out as `wiki_search, wiki_page` in some runs and `wiki_page, wiki_search` in others, and `WikipediaQuestionBusinessTest` fails in about one run in three (#68). It failed `make check` twice on #54.

## What Changes

- The fix in the unknown-tool reply lists the registered tool names sorted by name (Java `String` order), without duplicates. The order no longer depends on reflection, and the model reads the same text in every run.
- The unit tests in `platform-core` and research's business test expect the sorted list.

## Capabilities

### New Capabilities

### Modified Capabilities
- `platform-tool-errors`: the unknown-tool fix names the tools sorted by name.

## Impact

- `platform-core`: `UnknownToolResolver` and its tests.
- `agents/research`: `WikipediaQuestionBusinessTest`'s expected fix text.
