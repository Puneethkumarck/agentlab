## Context

Spring AI 2.1.1 sets the marks: `SYSTEM_AND_TOOLS` marks the system prompt and the last tool definition. `CONVERSATION_HISTORY` adds the last user message, and `cacheToolResults` the last tool result. That makes four, the most a request may have. Both loops already only add to the conversation.

## Goals / Non-Goals

**Goals:** the same caching as the team Slack agent, the regulation assistant and the study coach.

**Non-Goals:** moving the options of the four agents into `platform-core`, a one-hour lifetime, caching the groundedness judge.

## Decisions

- **Only `ModelOptionsFactory` changes** (AG-M2). Both loops and the fallback take their options from it.
- **Five-minute lifetime, as before.** A run ends within two minutes, and each read starts the time again.
- **Tests compare messages without their marks.** A mark moves to the newest question or tool result, so the same message can carry one in a request and none in the next. The API ignores the mark when it compares prefixes.

## Risks / Trade-offs

- A run that ends after its first call gets slightly dearer, since a write costs a quarter more than input → nearly every run looks something up first.
- The last call of a run writes an entry nobody reads → accepted, because a run does not know which call is its last.
