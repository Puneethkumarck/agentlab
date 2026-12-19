# Team Slack agent (agent 3)

Answers a team's questions in Slack from its GitHub repository. Its words are in [CONTEXT.md](CONTEXT.md), its decisions in [docs/adr](docs/adr) and its error codes in [ERRORS.md](ERRORS.md).

So far it has the first path only: mention it in a channel and the message gets ⏳, then one fixed reply in its thread, and the ⏳ goes. It calls no model and reads nothing from GitHub yet.

## Start it

1. Create a Slack app with the settings below and invite it to a test channel (`/invite @<the app>`).
2. Put its tokens in your shell. Keep them out of this repository; they are never logged.

   ```sh
   export SLACK_APP_TOKEN=...   # app-level token, starts with xapp-
   export SLACK_BOT_TOKEN=...   # bot token, starts with xoxb-
   ```

3. From the repository root, `docker compose up --build -d --wait` starts it beside the other agents. `./gradlew :agents:repodesk:bootRun` runs it alone.
4. Mention it in the channel. `docker compose logs repodesk` shows `AGL-RPD-0200` when it cannot connect.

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
3. `MentionHandler` leaves out mentions from bots, in edited messages and in direct messages, group ones included. For the rest it adds the ⏳, replies and removes the ⏳ through `SlackChannelAdapter`.

Slack closes a connection every few hours. The agent opens a new one when Slack asks for it, and closes the old one once Slack has greeted the new. It also checks every 5 seconds that the connection is still there. A failed attempt is repeated after 10 seconds, for as long as the agent runs.

Until messages are recorded (#152), an event Slack sends twice gets two replies.

| Setting | Default | Effect |
| --- | --- | --- |
| `application.slack.connect-timeout` | `2s` | The wait for a connection to Slack's Web API |
| `application.slack.read-timeout` | `5s` | The wait for an answer from it |
| `application.slack.open-timeout` | `10s` | How long a new socket may take until Slack's `hello` |
| `application.slack.check-interval` | `5s` | How often the connection is checked |
| `application.slack.retry-delay` | `10s` | The wait after a failed attempt to connect |

## Tests

Business tests start the whole agent against `StandInSlack` (`src/testFixtures`), which sends events over a real WebSocket and keeps one ordered log of what the agent acknowledged, reacted to and posted. The build removes the Slack tokens from every test's environment, so no test reaches the real Slack.
