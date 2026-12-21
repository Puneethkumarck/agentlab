# GitHub MCP server 2.4: `search_issues` finds nothing for plain words that are in the titles

## Summary

`search_issues` asks GitHub's search API for `search_type=semantic`. For a small private repository that search returned no result for single words that are in the titles and bodies of many issues, with `incomplete_results: false`. A model that uses the tool takes the empty answer as a fact: there is no such issue.

## Versions

| Component | Version |
| --- | --- |
| `github/github-mcp-server` | 2.4.1 (the latest release on 2026-12-19) |
| Mode | `http --read-only` |
| Call path | `tools/call` of `search_issues` |

## What the input is

`{"owner": "<owner>", "repo": "<repo>", "query": "variant"}` on a private repository with 104 issues, 15 of which hold the word.

## What the server does with it

It sends `search_type=semantic` with the query; the address is visible in the text of a rate-limit error. `search_pull_requests` does not and answers with `search_type: lexical`. The same queries sent to `GET /search/issues` on 2026-12-19:

| Query sent to the API | `semantic` | `hybrid` | `lexical` |
| --- | --- | --- | --- |
| `variant` | 0 | 15 | 15 |
| `variant in:title` | 0 | 9 | 9 |
| `variant is:open` | 0 | 11 | 11 |
| `news desk` | 2 | 19 | 19 |
| `"variant"` | 15, answered as `lexical` | 15 | 15 |

Quotes do not help a caller of the tool: `stripFreeTextQuotes` in `pkg/github/search_utils.go` takes them off free text before the search, so `"variant"` finds 0 through the server too.

## How to reproduce

Call the tool with a word that is in an issue's title, then send the same query to `GET /search/issues`.

## Impact

Searches by topic miss most or all issues, without a sign that they did. Searches that hold only qualifiers (`is:open label:bug`) are not affected.

## Suggested fix

Ask for `hybrid`, or repeat the search without `search_type` when the semantic one finds nothing. A parameter for the kind of search would let a host choose.

## Workaround in use

In use since #173, in `GitHubProjectAdapter.searchIssues` of the team Slack agent: the agent sends an issue search to `search_pull_requests`, which uses the lexical search, with `is:issue -is:pr` in front of the query. That tool adds `is:pr` only when the query does not hold it, and `-is:pr` counts. On 2026-12-19 this found the same as the lexical search for `variant` (17 by then), `checkpoint` (8) and `news desk` (21), and for phrases, `-word`, `NOT`, `OR`, parentheses and qualifiers. It rests on how 2.4.1 is written, so check it again with a new version.

Rejected: putting words in quotes, which the server strips; a REST client of our own beside the server; and reading all issues to filter them ourselves. Covered by `GitHubProjectAdapterIntegrationTest` (the query sent, issues only) and `ServedProjectTest` (the stand-in finds nothing by words through `search_issues`).

## Not covered

Whether semantic search works better on larger or public repositories, or only after the repository was indexed for it, was not checked. Of the server's source, only `search_utils.go` and the description of the tool were read.
