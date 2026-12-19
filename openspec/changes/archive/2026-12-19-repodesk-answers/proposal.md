# Answers from code and docs, with sources

## Why

A mention gets a fixed reply today. People want their question about the code or the docs answered, with links they can check (#142, spec #131).

## What Changes

- A mention runs an agent: the model searches and reads the repository through GitHub's official MCP server, then gives one answer: a plain part, the details and links to its sources, in about 120 words. When the sources do not hold the answer, the reply says so.
- The MCP server 2.4.1 runs beside the agent in docker compose, pinned and read-only, with two tools: read a file and search code.
- Our code decides what each call may read: the configured repository, on `main`. It refuses anything else.
- Code builds the links, marks answers that rest only on archived change records, and checks an answer before it is posted. One repair is allowed.
- A run that ends without an answer gets one fixed reply. Replies per cause are #145.
- A stand-in MCP server over a tiny made-up repository, for tests and later for evals.

## Capabilities

### New Capabilities

- `repodesk-answers`: how a question becomes an answer, what the agent may read, and how an answer is checked.

### Modified Capabilities

- `local-stack`: the stack also runs GitHub's MCP server, which cannot have a health check, and the team Slack agent gets the model key, the GitHub token, the server's address and the repository.

## Impact

- `agents/repodesk`: answer domain, engine, GitHub adapter, prompts, settings, stand-in, README, error codes.
- `compose.yaml`: service `github-mcp`; `repodesk` gets the model key and the GitHub token.
- New dependencies: Spring AI's Anthropic starter and the MCP Java SDK in the version Spring AI's BOM uses.
- `platform-core` is unchanged.
