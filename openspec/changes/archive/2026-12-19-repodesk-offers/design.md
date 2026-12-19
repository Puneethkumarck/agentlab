## Context

From Slack's docs, read on 2026-12-19:

- `reaction_added` carries `user`, `reaction` and `item` (`type`, `channel`, `ts`), not the text and not the thread. It needs `reactions:read`. Whether an app gets the event for its own reaction is not stated.
- `conversations.replies` with the `ts` of a message without replies returns that message. `oldest` and `latest` count only with `inclusive`. Whether the parent comes too when they are set is not stated. Read-only calls in the test channel on 2026-12-19: with both set to the `ts` of one message, Slack returns that message, and for a reply also its parent. For a missing message it answers `thread_not_found`. What is left of a deleted parent with replies was not seen there; the code drops a `tombstone`.

## Decisions

### D1. An offer is the message's IDs and an end, behind the port `Offers`

The event has no thread, so the offer keeps it. No text is kept: ADR-0002 allows none in the table that replaces this store in #152. Until then the store is in memory, and a restart forgets open offers. Ended offers are dropped when a new one is made, so the store stays small.

### D2. The text is read again when the offer is accepted

People accept what they see, so a message edited since is answered as it stands. One deleted since, or left without a question, gets no answer. The messages before it in the thread are read as for any question.

### D3. Taking an offer removes it

Every event has a thread of its own, so two people can accept at the same moment. One atomic removal gives one answer. The agent's own reaction is sorted out before that, so it cannot use up the offer.

### D4. The offer is stored before the 👀 is added

Otherwise a fast 👀 would find nothing. When Slack refuses the 👀, the offer is withdrawn and the failure logged. When Slack does not answer or fails, the 👀 may be there all the same, so the offer stays. The 👀 is added with one try, like the ⏳.

### D5. After acceptance, failures are answered

Someone asked, so the rule of a mention holds: every ⏳ ends in a reply. When the message cannot be read, the reply asks for a new message.

### D6. 24 hours from the offer

Measured by the agent's clock from the moment of the offer, as the setting `repodesk.offer.lifetime`.

## Risks

- Another app that adds 👀 by itself accepts too. The event does not say whether the user is a bot, and asking Slack needs one more scope. The cost is one answer per offer.
