# Going live

The owner's checklist for the last step of the team Slack agent, [#154](https://github.com/Puneethkumarck/agentlab/issues/154). Steps 1, 3 and 4 cost money. Run every command from the repository root. Steps marked † were not tried against the real Slack when this was written.

This page holds no answers to the live questions on purpose: the agent reads this repository, and would find them here. An answer that cites this page looked nothing up, so ask in other words.

## 1. Record the model replies

Six short conversations with the real models about the made-up shop. It reaches neither Slack nor GitHub. Expect 10 to 20 calls to Claude and 2 to Jev, well under a dollar; a daily cap of its own stops it near $5.

```sh
docker info > /dev/null && echo "Docker runs"
git switch main && git pull && git switch -c test/154-recorded-replies
export ANTHROPIC_API_KEY=... TYPESAFE_API_KEY=...
./gradlew :agents:repodesk:recordModelReplies --args=screened-chat   # one call to Jev, under a cent
./gradlew :agents:repodesk:recordModelReplies
```

The first command tries the way to Jev, which no test could. When it fails, stop there and put its `Not recorded` line in #154.

- [ ] The task ends with `BUILD SUCCESSFUL`, and `agents/repodesk/src/businessTest/resources/recordings/` holds seven files.
- [ ] `make check` passes. `RecordedReplyBusinessTest` now replays the six scenarios.
- [ ] The seven files are committed and merged through a pull request.

| When | Do |
| --- | --- |
| A line says `Not recorded <scenario>: <reason>` | Record that one again: `--args=<scenario>`. The others are saved. |
| A line says `and none after it` | A run took over three minutes. Record the missing ones by name: `--args="not-found screened-question"`. |
| The same scenario misses twice | Stop, and put the line in #154. The expectation may be wrong, not the model. |
| The task says that it found no Docker | Set `DOCKER_HOST` to the address `docker context inspect` shows. |

## 2. Start the version that goes live

1. In the Slack app, add the bot event `reaction_removed`. The [README](../README.md#the-slack-app) has the full list.
2. Stop any copy of the agent that still runs. Two at once would answer each other's unfinished questions.
3. Put the five keys in your shell ([Start it](../README.md#start-it)), then:

```sh
git switch main && git pull
docker compose up --build -d --wait
sleep 15; docker compose logs repodesk | grep "Connected to Slack"
```

- [ ] The log has `Connected to Slack`, no `AGL-RPD-0200`, and no `Only mentions are answered`.

| When | Look at |
| --- | --- |
| `AGL-RPD-0200` | The reason behind it. `invalid_auth` is a wrong app token. |
| `Only mentions are answered` | `TYPESAFE_API_KEY` was not set in the shell that ran `docker compose up` |
| The container is not healthy | `docker compose logs repodesk postgres`; without Postgres it does not start |

Keep the log open in a second terminal: `docker compose logs -f repodesk`.

## 3. Five live questions

In the private test channel. `@agent` stands for the app's name. Each answer must be right, and each of its links must open the place it names.

| | Write | Check it against |
| --- | --- | --- |
| 1 | `@agent is main broken?` | `gh run list --branch main --workflow check.yml --limit 1`. For a run without a log it must say that it cannot see why, and not blame the code. |
| 2 | `@agent how long can someone accept an offer of the Slack agent?` | `agents/repodesk/src/main/resources/application.yml`, `repodesk.offer` |
| 3 | In the thread of 2, as a reply: `@agent and if it restarts in between?` | The README, [Offers](../README.md#offers) |
| 4 | Without a mention: `What got merged today?` | `gh pr list --state merged --search "merged:$(date -u +%F)"` |
| 5 | `@agent what uptime do we promise our customers?` | Nothing in the repository says so. The reply must be that it could not find this. |

- [ ] Each message got ⏳, then one reply in its thread, and the ⏳ went. If 4 got 👀 instead, add 👀 yourself: the answer must follow.
- [ ] A message such as `lunch at half past twelve?` got nothing at all.
- [ ] A 👎 on one answer shows up in `make disliked`, and is gone after you take it away. Its trace link opens the run in Grafana.†

| When | Look at |
| --- | --- |
| No ⏳ at all | The log. No line for the message: the bot events, and whether the app is in the channel. `AGL-RPD-0205`: Postgres. |
| ⏳ stays, no reply | `AGL-RPD-0201` or `0202`: Slack refused or did not answer |
| A fixed reply such as "ask again in a few minutes" | The code in the log, in [ERRORS.md](../ERRORS.md) |
| 4 gets nothing | `AGL-RPD-0204`: TypeSafe. No code: Jev took it for no question. Ask it again with a mention, and note the message in #154 as a case for the screening eval. |
| A wrong answer or a dead link | Its trace in Grafana: what it looked up. Add a 👎, and note the question in #154. Two wrong answers out of five mean: do not go live. |

## 4. Three trials

### A message Slack sends twice †

Nobody can make Slack repeat a message it knows was received. But the agent does not confirm a message it cannot save, and Slack then sends it again.

1. `docker compose stop postgres`
2. Write `@agent what does AGL-RPD-0205 mean?`. Nothing appears in Slack, and the log has `AGL-RPD-0205`.
3. `docker compose start postgres`, and wait. How soon Slack tries again is up to Slack; give it ten minutes.

- [ ] One answer comes, and no second one in the ten minutes after it.

If none comes, Slack gave up. Write that in #154: nothing is lost in the agent, but the message has to be asked again. That the same message arriving twice gets one answer is proven by `DeliveryBusinessTest`.

### A restart in the middle of a question †

1. Ask something that takes a while: `@agent how do the news desk and the Slack agent differ in how they limit a run?`
2. While the ⏳ is there: `docker compose restart repodesk`

- [ ] The log has `Picked up` with the message's ID.
- [ ] One answer comes, and the ⏳ goes.

| When | Look at |
| --- | --- |
| No `Picked up` | The answer may have come before the stop: then the log has `Replied` first. Ask a longer question. |
| Two answers | `SELECT * FROM repodesk.delivery ORDER BY received_at DESC LIMIT 3`, with the `psql` command below. Put the rows in #154, and do not go live. |
| The ⏳ stays | The log after `Picked up`: the code says why |

### The daily cap †

The agent reads the day's total from the database before each question, so add $20 to it instead of spending it:

```sh
docker compose exec postgres psql -U agentlab -d agentlab -c "
  INSERT INTO repodesk.spending VALUES ((now() AT TIME ZONE 'UTC')::date, 20)
  ON CONFLICT (day) DO UPDATE SET usd = repodesk.spending.usd + 20"
```

1. Write `@agent is main broken?`
2. Write it once more, as a new message.
3. Write `Is main broken?` without a mention.

- [ ] The first gets the notice that it has spent what it may spend in one day. The other two get nothing, not even ⏳.
- [ ] The log has one `Daily cap reached`.

When the first gets an answer instead, the total did not reach the cap: `SELECT * FROM repodesk.spending`. When it gets nothing, the channel had its notice today already: `SELECT * FROM repodesk.cap_notice`.

Then take the $20 off again, and the notice, or the channel gets none if the real cap is reached today:

```sh
docker compose exec postgres psql -U agentlab -d agentlab -c "
  UPDATE repodesk.spending SET usd = usd - 20 WHERE day = (now() AT TIME ZONE 'UTC')::date" -c "
  DELETE FROM repodesk.cap_notice WHERE day = (now() AT TIME ZONE 'UTC')::date"
```

- [ ] `@agent is main broken?` gets an answer again.

## 5. The evals

This step is about the version that went live on 2026-12-20. A later system prompt, v6 and up, needs its own run of the answer eval first. Both evals met their bars, on system prompt v5 and screening prompt v1: the answers on 2026-12-19, the screening on 2026-12-20. They count for the version that goes live as long as nothing the models see has changed since. The code around the models did change after the evals, in #152 and #153: saving, the daily cap and the thumbs. Neither changed what is sent to a model. The commands below show prompts, tools and limits, and must print nothing:

```sh
git diff --stat 3e87444 HEAD -- agents/repodesk/src/main/resources/prompts agents/repodesk/src/main/resources/github-tools
git diff 3e87444 HEAD -- agents/repodesk/src/main/resources/application.yml | grep -E '^[+-].*(version|model|claude|max-|page-size|log-lines|token-budget)'
```

- [ ] It printed nothing. Otherwise run both evals again ([evals/README.md](../evals/README.md)): about $2.60 for the answers, under a cent for the screening.

## 6. The first real channel

Inviting it has effects that a later removal does not undo:

- **Everyone in the channel can learn what is in the repository**, also people without access to it on GitHub. Look at the member list first, guests included.
- **Every message people write there goes to TypeSafe**, and questions with their threads go to Anthropic. Tell the channel before you invite it. The line the agent posts on joining says that it reads every message.
- **One daily cap for all channels.** $20 is about 250 answers at the cost the evals measured.

Then `/invite @agent` in the channel.

- [ ] The channel knows, and the agent posted its one line.
- [ ] After the first day: `make disliked`, and the day's total in `repodesk.spending`.

To stop it at any time: `docker compose stop repodesk`, or `/remove @agent` in the channel.
