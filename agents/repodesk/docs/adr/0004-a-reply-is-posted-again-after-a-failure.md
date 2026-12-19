# A reply is posted to Slack again after a failure

The base Architecture Standards allow a client to retry a write only when the other side accepts an idempotency key. Slack documents none for `chat.postMessage`, and says that a message may have been posted although the call failed. Without another try, one short failure at Slack loses an answer that was already paid for, and the person sees ⏳ for ever. So this agent may try the post again, at most twice.

It never does so blindly. Before each new try, and after the last, it reads the thread after the question and looks for its own message with the same words. When it finds one, it is done. When it cannot read the thread, it does not post again. This exception covers the reply in Slack only. The line on joining a channel is the subject of #184.

## Considered options

- **No retry, as the standard says.** Never two replies, but a lost answer for every short failure. Rejected.
- **A mark in Slack's message metadata.** A surer way to find the message. Its documentation is unclear on whether a bot token may set it, and we have not tried it. Left open.

## Consequences

- Two questions in one thread that get the same fixed reply at the same moment can end with one reply, when the outcome of the first post is unknown.
- The search in the thread was tested against a stand-in, not against the real Slack.
- A restart in between is covered by ADR-0002, which uses the same look in the thread.
