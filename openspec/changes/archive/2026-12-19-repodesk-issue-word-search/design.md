## Context

`search_issues` sends `search_type=semantic` and takes the quotes off free text first, so quoting words, as #173 proposed, changes nothing. `search_pull_requests` uses the normal search. It adds `is:pr` only when the query does not hold it, and `-is:pr` counts as holding it.

## Decisions

**D1. The adapter sends an issue search to `search_pull_requests`, with `is:issue -is:pr` in front of the query.** GitHub needs one of `is:issue` and `is:pr`, so both parts are needed. They stand in front, so that an open quote in the query cannot swallow them. The rest of the query is passed on as written: quotes, `OR`, `NOT`, `-` and qualifiers keep their meaning.

**D2. The model keeps its tool `github_search_issues`,** with the words the server itself uses for the normal search. The old description asked for natural language, and a sentence finds nothing in a search that needs every word. The advice to filter by `status:` goes too: on 2026-12-19 `status:"In progress"` found 0 through the server and through the API. An error names `search_issues`, the tool the model called, not the one used behind it.

**D3. `search_issues` stays on the server's allowlist.** It is read-only, and removing it would break an agent that is still running.

## Alternatives

- Calling GitHub's REST API ourselves: a second client beside the one ADR-0003 chose.
- Filtering `list_issues` ourselves: many pages for each search.

## Risks

- [A new server version changes how `is:pr` is added] → the version is pinned, GitHub then refuses the query or the results turn into pull requests, and the README's steps for a new version name this search.
