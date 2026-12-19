## Context

Facts read from the sources of Spring AI 2.1.1 and the docs of TypeSafe and Slack on 2026-12-19:

- Spring AI's System One auto-configuration fails startup when `spring.ai.model.decision=systemone` and the key is missing or blank.
- `SystemOneClient` retries 408, 429, 5xx and connection failures itself and honours `Retry-After`. Its error messages hold the server's body, its retry template logs them, and an observation puts them on the span.
- The call does not go through `ChatClient`, so the advisors for run cost, guards and fallback do not see it.
- A choice answer holds `choice`, `probabilities` and `confidence`. Jev has no refusals.
- `jev-1.16.0` costs $0.042 per million input tokens, output is free. Half price until 2026-12-31. `jev-latest` points to 1.14.0.
- Slack delivers a mention as `app_mention` and as `message`. The Slack app already has the events `message.channels`, `message.groups` and `member_joined_channel` and their scopes (#140). Slack's page does not say outright that a bot gets `member_joined_channel` for its own join.

## Decisions

### D1. `app_mention` stays the way a mention arrives; a `message` that mentions the agent is dropped

Either event alone would do. Keeping `app_mention` leaves answered mentions as they are. Dropping the other copy needs the agent's user ID, which `auth.test` gives; it is asked for once and kept. While it cannot be read, the message is not screened: otherwise one mention could get two replies.

### D2. Code decides first, by an allowlist

A message is screened when a person wrote it (`user` set, no `bot_id`), it is in a channel, not edited, holds text, and has no subtype or one of `file_share`, `thread_broadcast` and `me_message`. Everything else Slack sends as a `message`, join notices and edits included, is dropped.

### D3. The client is built in the agent, not by Spring AI's auto-configuration

With the auto-configuration the agent could not start without a key. `ScreeningConfiguration` builds `SystemOneDecisionModel` only when the key is set; `spring.ai.model.decision` stays `none`. It also sets a connect timeout, which the auto-configuration cannot, and an error handler that leaves the server's body out of the exception, so no text someone wrote can come back through a log line or a span.

Without a key nothing is screened. That is our reading, not the owner's decision: the stack and the tests must start without keys.

### D4. The input guards run before Jev

AG-G3 asks for code checks before the model. They also settle a case the answer could not: a question with a secret, an e-mail address or a known injection marker is refused by the answer's guard, so without a mention it would get a "I stopped" reply nobody asked for. Such a message is ignored before anything is sent to TypeSafe. The earlier messages of a thread are not guarded, as in answers.

### D5. Text is data, separated by the protocol

The question and its three options are a prompt of their own (`repodesk-screening`, AG-P1) and never hold message text. The message, its writer and the thread go into `state` as named fields. `ThreadExcerpt` numbers the people and cuts the thread as for an answer, so no Slack ID is sent. Jev is told that the messages are what to judge, not instructions. What it does with a hostile message is measured in #151.

The worst a hostile message can do is get itself answered, which a mention does anyway.

### D6. The chosen option decides

TypeSafe advises thresholds tuned on own data. There is none before #151, so the option Jev chooses is the decision. The probability of "answer" is on the span, for that tuning.

### D7. Silence on any failure

The screening is its own step before the ⏳. Whatever it throws (TypeSafe, Slack while reading the thread, an answer with an unknown option) leaves the channel untouched and is logged with a code. The thread is read once and passed on to the answer.

One try and two more, 1 s to connect, 3 s to answer, and no try after 5 s: at most about 9 s. There is no fallback model and no circuit breaker: AG-M7 is about getting an answer in spite of an outage, and here silence is what was asked for.

### D8. Own span, own price

A screening has no run. It gets an observation `agentlab.screening` with the decision, the cost and the model, and Spring AI's `decision` span with the tokens below it. The price is `repodesk.screening.input-price`: `agentlab.model.prices` keeps only prices of the chat models. The list price is set, so the cost is never told too low.

### D9. The line on joining

`member_joined_channel` with the agent's own ID. It is posted with the tries of every Slack call. After a lost answer the line could appear twice, which is better than a channel that is not told. Nothing is read from the channel's history.

## Risks / Trade-offs

- Two `MUST` rules name `ChatClient` (AG-M2) and a fallback (AG-M7). The owner chose Jev; an ADR for it goes to the owner as an issue of its own.
- How long TypeSafe keeps requests of a standard account is not on the pages read. The README says so.
- Until #152 an event sent twice can give two replies, and until #153 nothing caps the spending over a day.
