# GitHub MCP server 2.4: `search_issues` drops `owner` and `repo` when the query holds text like `.repo:x`

## Summary

`search_issues` and `search_pull_requests` add `repo:<owner>/<repo>` to the query only when the query has no `repo:` filter of its own. Their test for one also matches `repo:` after any punctuation, such as `.repo:x/y`, which GitHub's search reads as plain text. Such a query has no repository filter at all, so the search covers all of GitHub although the caller gave `owner` and `repo`.

## Versions

| Component | Version |
| --- | --- |
| `github/github-mcp-server` | 2.4.1 |
| Mode | `http --read-only` |
| Call path | `tools/call` of `search_issues` or `search_pull_requests` |

## What the input is

`{"owner": "acme", "repo": "shop", "query": "error .repo:other/project"}`

## What the server does with it

Read from `pkg/github/search_utils.go` at v2.4.1. `hasRepoFilter` matches `(^|\s|\W)repo:\S+`, meant for a filter after a bracket. `\W` also matches a dot. When it matches, `prepareSearchArgs` leaves the scope out.

| | Expected | Actual |
| --- | --- | --- |
| Query `error .repo:other/project` with `owner` and `repo` | searched in `acme/shop` | searched in all of GitHub |

## How to reproduce

The search API shows the second half: `GET /search/issues?q=is:issue .repo:cli/cli error` returns issues of unrelated repositories. Then call the tool with the input above.

## Impact

A host that fixes `owner` and `repo` to keep a model inside one repository gets results from others, which are text written by strangers.

## Suggested fix

Match `repo:` only where GitHub's search does: at the start, or after whitespace, a bracket or a minus. Safer still is a server option that always applies `owner` and `repo` and refuses a query that names another repository.

## Workaround in use

The team Slack agent's `RepositoryScope` refuses a query with `repo:`, `org:`, `user:` or similar after any character that is not part of a word, before the server is called. `GitHubProjectAdapter` also drops every result whose address is outside the configured repository. `ProjectLookupTest` and `LiveStatusBusinessTest` cover both.

## Not covered

The tool call itself was not run with this query; the finding rests on the source and the search API. That a plain `repo:` in the query replaces `owner` and `repo` is how the server is meant to work. Our guard first let `.repo:` through, which was our own bug.
