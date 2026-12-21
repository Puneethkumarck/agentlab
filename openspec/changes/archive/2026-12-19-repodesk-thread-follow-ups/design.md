## Context

`conversations.replies` with a bot token returns a thread, oldest first, in pages of up to 1,000 (200 recommended), with `response_metadata.next_cursor` while there is more. `latest` leaves out messages at or after a time. Internal apps may call it 50 times a minute. Checked against Slack's docs and, read-only, with the owner's app on 2026-12-19: the app has the scopes, and `auth.test` gives the bot's `user_id` and `bot_id`. The docs do not say whether the first message comes again on later pages, or how a bot's message looks here.

## Goals / Non-Goals

**Goals:** a follow-up is understood whoever wrote what came before; nothing from the thread is stored or logged.

**Non-Goals:** trying a failed Slack call again (#145); messages without a mention (#149); files and attachments in a thread; a mention without a question in a thread, which is still asked for one.

## Decisions

**D1. The thread is read for each question, only when the message is in one.** The read stops at the question itself (`latest`), so a message written while the agent works does not change what was asked. All pages are followed, because the newest messages are on the last. A message seen twice counts once.

**D2. Own replies are recognised by `auth.test`.** It is called with each thread, beside the read: no state, and it stays right when the app is installed again. A message is the agent's own when its `user` or `bot_id` is. Alternative: `authorizations` in the event; the docs do not promise that it names the bot.

**D3. Writers are numbered, not named.** People get `person 1`, `person 2` in the order they first wrote, the asker too, and a mention of one of them in a message or in the question gets the same name. The adapter turns Slack's markup into a mark that typed text cannot look like by accident, and the domain turns the mark into the name. The model needs to tell them apart, not to know who they are, so no Slack ID reaches it. Display names would need another scope and put names in the provider's hands.

**D4. The cut keeps the first message and the newest.** `repodesk.thread.max-chars` is 6,000. One message gets at most a quarter of it, marked when shortened, so at least the first and the three newest are there. Messages in between are left out and counted. The rule is in the domain (`ThreadExcerpt`), and the size counts characters as they are sent.

**D5. The thread goes into the user message, before the question, fenced.** The system prompt stays the same for every question, which keeps it cached. Placeholders in the prompts are filled in one pass, so a message that holds `%QUESTION%` changes nothing.

**D6. A thread that cannot be read gets the fixed reply.** An answer to "and if it refuses?" without the thread would be a guess. The log says why, with the codes of other Slack failures.

**D8. The thread is withheld from the recorded history.** The platform writes each model call's messages to a log record (ADR-0002), which Docker exports to Loki. That is the full run history AG-C1 asks for, and it would store the thread, which #144 rules out. The messages are marked as withheld on the user message and the recorder puts a note in their place. The question, the tool results and the answer are recorded as before. The price: whoever looks into a run later reads the thread in Slack, as it is then.

**D7. The input guard still checks only the question.** It refuses a whole run. One old message with an address or an odd phrase would make a thread unanswerable for good. Thread text is treated like a tool result: fenced, and the output guard and the answer's checks apply to what comes out.

## Threat note

Anyone in the channel can write into a thread, so it is a new way in for an instruction. It adds nothing to what the agent can do: it reads one repository and replies in that thread. A person could write a fake reply of the agent; only messages Slack attributes to the bot are marked `you`. Old answers of the agent may be out of date or rest on planted text, so they are never a source: the checks accept only what was read in this run.

## Risks / Trade-offs

- The thread is sent on every step: 6,000 characters are about 1,700 tokens, 17,000 in a run of ten steps. That fits beside the results in the budget of 200,000.
- The stand-in follows the docs for a bot's message → the owner's first try in the test channel shows whether own replies are recognised.
- The middle of a long thread is lost → the model is told, and can say what is missing.
