## Why

The team Slack agent answers only messages that mention it. People should be able to ask as they would ask a colleague, and the agent should stay silent on everything that is not a question for it (#149, spec #131).

## What Changes

- The agent reads every new message a person writes in its channels. Code skips mentions (answered as before), bots, edits, direct messages and Slack's own notices. Every other message is screened.
- Screening asks Jev, TypeSafe's decision model, through Spring AI's `DecisionModel`: answer, offer or ignore. Only "answer" leads to a ⏳ and a reply. "Offer" means silence until #150.
- A screening that fails or times out ends in silence, with a code in the log.
- On joining a channel the agent posts one line: which repository it answers from, and that it reads every message.
- Each screening is traced with its decision and cost, without text.
- Without `TYPESAFE_API_KEY` the agent starts, warns once and answers mentions only.

Not in this change: 👀 offers (#150), tuning on labelled messages (#151), deliveries sent twice (#152), the daily cap (#153), recorded replies (#154).

## Capabilities

### New Capabilities

- `repodesk-screening`: which messages are screened, what is asked of whom, what each decision leads to, failure, privacy, cost and the line on joining.

### Modified Capabilities

- `repodesk-slack-mentions`: a message without a mention is no longer always ignored.
- `local-stack`: the team Slack agent also gets the TypeSafe key.

## Impact

- `agents/repodesk` only: listener, two message handlers, a screening port and its TypeSafe adapter, settings, one prompt, README, threat model, error codes. `platform-core` does not change.
- New dependency `spring-ai-systemone` (managed by the Spring AI BOM).
- Message text goes to a second company, TypeSafe. The owner decided so on 2026-12-19.
