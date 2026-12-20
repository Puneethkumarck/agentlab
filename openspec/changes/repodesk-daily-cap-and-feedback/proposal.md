# Team Slack agent: daily cap and feedback

## Why

Nothing limits what the agent spends in a day: a busy channel or a loop runs up a bill. And nobody can tell the owner which answers were wrong (#153, parent spec #131).

## What Changes

- The agent adds up what its screenings and answers cost, per UTC day, in Postgres. At $5, a setting, it stops screening and answering until the next UTC day.
- The first person who asks in a channel after that gets one fixed notice as the reply in their thread. Later ones that day get nothing.
- 👍 and 👎 on an answer are saved beside its run ID. Taking the reaction away removes them. A gauge shows how many of each there are.
- `make disliked` lists the answers with a 👎: when, how many, a link to the thread and a link to the trace.
- `platform-core` gets an advisor that reports the cost of each model call as it happens.
- The owner adds the bot event `reaction_removed` to the Slack app. Its scope, `reactions:read`, is there already.

## Capabilities

### New Capabilities

- `repodesk-daily-cap`: what counts as spending, when the agent stops, and what the channel sees.
- `repodesk-feedback`: 👍 and 👎 on answers, the metric and the list.

### Modified Capabilities

- `repodesk-deliveries`: the database holds three more tables, one with the Slack IDs of people who reacted; work picked up is under the cap too.
- `repodesk-slack-mentions`: a mention gets no answer once the cap is reached.
- `repodesk-answers`: the same, for a mention with or without a question.
- `repodesk-screening`: nothing is screened and no offer accepted once the cap is reached.

## Impact

- `agents/repodesk`: the channel handlers, the Slack listener, the Jev and answer adapters, two adapters in `infrastructure.db`, one migration, an actuator endpoint, settings, documents.
- `platform-core`: one new advisor, used by this agent only. No open pull request changes the module.
- The paid evals set a cap of their own, because they spend more than a day's worth at once.
