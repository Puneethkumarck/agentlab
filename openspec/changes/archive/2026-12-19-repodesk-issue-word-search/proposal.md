## Why

The team Slack agent finds almost no issue by the words in it (#173). `search_issues` of GitHub's MCP server 2.4.1 asks for a semantic search, which returned nothing for `variant`, a word in 17 issues. The agent takes that as "there is no such issue".

## What Changes

- Issues are searched with GitHub's normal search, through the server's other search tool.
- The model is told that the search needs the words themselves, not a description.
- The stand-in's `search_issues` finds nothing by words, as the real one does, so a step back to it fails the tests.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: an issue is found by its words.
- `repodesk-frozen-copy`: the stand-in's two ways to search issues.

## Impact

`agents/repodesk` only. No new tool, permission or token.
