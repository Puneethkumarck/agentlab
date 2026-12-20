## Context

Spring AI 2.1.1 sets a cache mark on the system prompt, the last tool definition, the last user message (`CONVERSATION_HISTORY`) and the last tool result (`cacheToolResults`). That is four marks, the most a request may have. Anthropic looks back from each mark for an earlier entry, so each step reads what the last one wrote.

## Decisions

- **Marks on the history, through Spring AI's own options.** They sit in `ModelOptionsFactory` like before (AG-M2). The five-minute lifetime is enough: a run ends within two minutes, and each read starts the time again.
- **The reminder is kept in `RunAnswer`**, the state of a run's answer that the advisor already has. There is at most one for each run. The advisor puts the reply and the reminder back at their place in every later request, before the finish notice counts its messages.
- **Cost without a cache, not "saved", is the metric.** The first call of a run writes more than it reads, so what a run saved can be negative, and a summary drops negative values. The dashboard subtracts the two sums.
- **Not here:** another model, a one-hour lifetime, clearing old results. The issue says why.

## Risks

- A run of one or two steps gets a little dearer: a write costs a quarter more than input. Nearly all runs take three steps or more.
- Two runs at the same time share only the system prompt and the tools, as today.
