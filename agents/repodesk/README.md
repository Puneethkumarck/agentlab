# Team Slack agent (agent 3)

Answers a team's questions in Slack from its GitHub repository. Its words are in [CONTEXT.md](CONTEXT.md), its decisions in [docs/adr](docs/adr) and its error codes in [ERRORS.md](ERRORS.md).

So far it answers mentions, from code and documents: the message gets ⏳, then one answer in its thread with links to the sources, and the ⏳ goes. Issues, pull requests and CI runs are #143, earlier messages of a thread #144. Until #145 to #153 are in, keep it in a private test channel.

## Start it

1. Create a Slack app with the settings below and invite it to a test channel (`/invite @<the app>`).
2. Make a fine-grained GitHub token that can read the contents of the one repository and nothing else.
3. Put the tokens in your shell. Keep them out of this repository; they are never logged.

   ```sh
   export SLACK_APP_TOKEN=...   # app-level token, starts with xapp-
   export SLACK_BOT_TOKEN=...   # bot token, starts with xoxb-
   export GITHUB_READ_TOKEN=... # the GitHub token
   export ANTHROPIC_API_KEY=... # every answer is a paid model run
   export REPODESK_REPOSITORY=owner/name   # optional; AgentLab itself by default
   ```

4. From the repository root, `docker compose up --build -d --wait` starts it beside the other agents, with GitHub's MCP server. `./gradlew :agents:repodesk:bootRun` runs it alone and needs that server at `GITHUB_MCP_URL` (default `http://localhost:8090`).
5. Mention it in the channel. `docker compose logs repodesk` shows `AGL-RPD-0200` when it cannot connect.

With neither token it starts, reports healthy and stays disconnected, with one warning in the log. With only one it does not start.

### The Slack app

| Setting | Value |
| --- | --- |
| Socket Mode | on |
| App-level token scope | `connections:write` |
| Bot token scopes | `app_mentions:read`, `chat:write`, `reactions:write` |
| Bot events | `app_mention` |

## How a mention is handled

1. `SlackSocket` keeps a Socket Mode connection open. `SlackConnection` acknowledges each event before anything else, so Slack does not send it again.
2. `AppMentionListener` picks out `app_mention` events and works on each in a thread of its own, so a slow reply holds up no other message.
3. `MentionHandler` leaves out mentions from bots, in edited messages and in direct messages, group ones included. For the rest it adds the ⏳, has the question answered, replies and removes the ⏳ through `SlackChannelAdapter`. A mention without a question is asked for one.

Slack closes a connection every few hours. The agent opens a new one when Slack asks for it, and closes the old one once Slack has greeted the new. It also checks every 5 seconds that the connection is still there. A failed attempt is repeated after 10 seconds, for as long as the agent runs.

Until messages are recorded (#152), an event Slack sends twice gets two replies.

| Setting | Default | Effect |
| --- | --- | --- |
| `repodesk.repository` | `REPODESK_REPOSITORY`, or AgentLab | The one repository it reads, on `main` |
| `repodesk.old-plans` | `openspec/changes/archive` | Files below this folder are old plans |
| `repodesk.run.max-steps`, `.token-budget`, `.timeout` | `10`, `200000`, `120s` | The limits of one run |
| `repodesk.tools.result-max-chars` | `12000` | The size of one tool result |
| `repodesk.tools.search-page-size` | `10` | Files in one page of search results |
| `application.clients.github.connect-timeout`, `.read-timeout` | `2s`, `10s` | The waits for GitHub's MCP server |
| `application.slack.connect-timeout` | `2s` | The wait for a connection to Slack's Web API |
| `application.slack.read-timeout` | `5s` | The wait for an answer from it |
| `application.slack.open-timeout` | `10s` | How long a new socket may take until Slack's `hello` |
| `application.slack.check-interval` | `5s` | How often the connection is checked |
| `application.slack.retry-delay` | `10s` | The wait after a failed attempt to connect |

## How a question is answered

1. `ToolLoopAnswerAdapter` runs the platform's tool loop on `claude-opus-5-5`, with the run's budget, the input and output guards and one trace. The run in the trace holds the cost, the steps and the paths of the sources (`agentlab.run.sources`).
2. The model has two of GitHub's tools, read a file and search code, and `final_answer`. `RepositoryLookup` checks each call and refuses another repository, ref or commit. `GitHubMcpAdapter` then builds the real call: the configured repository, on `main`.
3. Each file or folder read gets a source number. Search results have none: they are leads, from an index that may be some commits behind.
4. `AnswerValidator` checks the answer: its parts, at most 180 words, source numbers that exist, no link to anything that was not read, and nothing that notifies people. An invalid answer gets one repair.
5. `ReplyWriter` and `SlackText` build the reply. Code writes the links, escapes Slack's syntax in what the model wrote, and adds a line when every source is an old plan.

**Size of a result.** Each result is sent again on every later step, so nine results are sent 45 times in a run of ten steps. 12,000 characters, about 4,000 tokens, keeps that within the 200,000 tokens. The model cannot read past the cut, but a search finds passages further down.

**What it can reach.** It holds private data, the repository, and reads text anyone may have written. It sends data out only as a reply in the thread where it was asked. Tool calls go to GitHub alone, links go only to what was read, Slack makes no links of its own (`parse: none`), and link previews are off.

### GitHub's MCP server

Docker compose runs GitHub's official server ([ADR-0003](docs/adr/0003-github-through-githubs-mcp-server.md)) read-only, with two tools, pinned by version and digest. It holds no token and has no host port: the agent sends the token with each request.

The model sees a copy of the two definitions, `src/main/resources/github-tools/v2.4.1.json`, less the parameters our code sets. For a new server version, save the `name`, `description` and `inputSchema` of both tools from its `tools/list` under the new version, change `SERVER_VERSION` in `GitHubToolDefinitions` and the image in `compose.yaml` together, and compare the results with what `StandInGitHub` gives. A test fails while the versions differ.

## Tests

Business tests start the whole agent against `StandInSlack` (`src/testFixtures`), which sends events over a real WebSocket and keeps one ordered log of what the agent acknowledged, reacted to and posted. `StandInGitHub` is GitHub's MCP server over a small made-up shop (`src/testFixtures/tiny-repository`), in the shapes version 2.4.1 gave on 2026-12-19. Model replies are scripted; recorded ones come with #154. The build removes the Slack and GitHub tokens from every test's environment, so no test reaches the real ones.
