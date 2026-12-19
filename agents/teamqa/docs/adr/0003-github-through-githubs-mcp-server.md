# GitHub is read through GitHub's own MCP server

The team Slack agent reads code, docs, issues, pull requests and CI runs. It does so through GitHub's official MCP server instead of tools of our own, as agent 1 has. That brings tools GitHub maintains, and makes this agent the lab's first MCP client; agent 8 later builds a server.

The price is less control over tool descriptions, result sizes and links, and tools that can do more than we need. So access is narrowed in four places: the server runs read-only, only an allowlist of its tools reaches the model, its token can read this one repository, and our code sets the repository on every call and refuses any other. The last one matters because the tools take the repository as an argument: text hidden in an issue could otherwise send the agent to a public repository an attacker controls.

## Considered options

- **About six read-only tools of our own.** Full control over descriptions, result sizes and citations, and replayable like agent 1's. The safer default, and more code. Not chosen; the owner's call.
- **Both, compared on the same questions.** Teaches the most, and roughly doubles the tool work before the first useful answer. Left for agent 8.

## Consequences

- The model picks its own searches, so recorded replies cannot cover an eval. Evals and tests run against a stand-in MCP server that offers the same tools over a frozen copy of the repository, its issues, pull requests and CI runs.
- A new server version can change tool names, inputs or results, so its version is pinned.
