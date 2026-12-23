# Context Map

## Contexts

- [Platform](./platform-core/CONTEXT.md): the words every agent shares (run, step, budget), used by `platform-core`, `platform-test`, `platform-eval` and `platform-slack`
- [Research assistant](./agents/research/CONTEXT.md): agent 1, answers one factual question from public sources and cites them

- [Stablecoin news desk](./agents/newsdesk/CONTEXT.md): agent 2, turns one captured day of news feeds into a digest of stories about stablecoins and AI agents that handle money, built as six variants
- [Team Slack agent](./agents/repodesk/CONTEXT.md): agent 3, answers a team's questions in Slack threads from its GitHub repository
- [Regulation assistant](./agents/regulation/CONTEXT.md): agent 4, answers questions about stablecoin and crypto-asset law and cites the exact provisions
- [Study coach](./agents/coach/CONTEXT.md): agent 5, teaches one course over many sessions, remembers the learner and asks again before they forget

## Relationships

- **Research assistant → Platform**: each question is one run; a research report is what a run that ends with an answer returns
- **Stablecoin news desk → Platform**: each digest request is one run unless its stored digest answers it, and every variant is a workflow; long runs keep checkpoints and can resume
- **Stablecoin news desk ↔ Research assistant**: none; both cite only what their own run read, but a news desk citation points to a feed item, a research citation to a source
- **Stablecoin news desk ↔ Team Slack agent**: none; both are in Slack, each through an app of its own. The news desk posts digests to one channel and reads no messages there; the team Slack agent answers questions in any channel it is invited to
- **Team Slack agent → Platform**: each question it looks up is one run; a thread is not a platform session, since many people share it and the agent stores none of it
- **Regulation assistant → Platform**: each question is one run, a tool loop like the research assistant's
- **Regulation assistant ↔ Stablecoin news desk**: none; both use the word corpus, but the news desk's is private and grows with each capture, and the regulation assistant's is a few official acts that only a person changes
- **Study coach → Platform**: each turn is one run, a tool loop; it is the first agent with platform sessions
- **Study coach ↔ Regulation assistant**: none; both use the word question, but there a person asks it and here the course does
