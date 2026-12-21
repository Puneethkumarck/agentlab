## Context

`RunContext.messagesBeforeFallback` counted the messages a request shares with the history at the switch. That holds for one conversation per run. A vote's repair shares only the system message with the vote that switched, so its own earlier reply counted as written after the switch.

## Goals / Non-Goals

**Goals:** no thinking of the primary in any request to the fallback model; the fallback's own thinking kept, as a tool loop needs it.

**Non-Goals:** dropping thinking on the way back to the primary: a switched run never goes back.

## Decisions

**D1. Remember what the fallback wrote, not where the switch was.** The advisor records the thinking blocks of each fallback reply in the run and keeps only those. A block it does not know is dropped. That is the safe side: dropping one costs some context, sending a foreign one may be refused.

**D2. Compare blocks, not messages.** A block carries the provider's signature, so two replies do not share one, and a message rebuilt on its way through a loop still matches.

**D3. Each run keeps its own blocks.** A child run has its own conversation, so nothing is shared with the parent. The switch itself still counts for the whole family.

## Risks / Trade-offs

- [A loop that changes a block's text or attributes would lose it] → no loop here does; the tool-loop tests check that the block comes back.
