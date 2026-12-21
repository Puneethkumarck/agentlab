# A picture follows the answer in the same thread

ADR-0005 keeps one reply in the thread of the question as the only way out, and asks for a new decision before anything else goes out. An answer that explains a flow is easier to follow with a small diagram (#172). Slack shows an uploaded picture as a message of its own. So after an answer, the agent may upload one picture: to the same thread, for the same people. The owner decided this on 2026-12-20.

The picture carries nothing that the reply could not carry. The model gives names of boxes and arrows as data, and code checks them as it checks the text: no link to something that was not read, nothing that notifies people, no secret. Code draws the picture itself and loads nothing for it. The model chooses neither the channel nor the thread.

The upload is tried once. ADR-0004 covers the reply only, and a lost picture costs nothing that the answer does not say.

## Considered options

- **No pictures.** The narrowest way out. Rejected by the owner, because a flow in words is hard to follow.
- **A picture inside the reply.** It needs a public address, or an upload before the answer, and then a failed upload delays the answer. Rejected.
- **A drawing service or markup from the model.** Text from the repository would go to one more company, or markup could load something. Rejected.

## Consequences

- The Slack app needs the bot scope `files:write`. It lets the token upload files to each channel the agent is in. Without it, answers go on without pictures.
- Everything else in ADR-0005 stays: a direct message, another channel, a write to GitHub or a fetched address still needs a new decision.
- A picture is a message of the agent's own that no table records. So the search for a reply at a restart, and the thread the model reads, leave the agent's own messages with files out.
