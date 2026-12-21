# Messages are screened by Jev, without a fallback

Every message without a mention is screened: answer, offer or ignore. The owner chose TypeSafe's decision model Jev for this on 2026-12-19, instead of `claude-haiku-5-5`. Jev returns an option with a probability and no text, at a small part of the price of a chat model. That departs from the Agent Engineering Standards in four places, and from the base standards in two.

- **Not through `ChatClient` (AG-M2).** Jev is called through Spring AI's `DecisionModel`. The platform's budget and cost advisors do not see the call, so each screening is a trace of its own with its cost.
- **No fallback model and no circuit breaker (AG-M7).** After at most three tries the agent stays silent and logs `AGL-RPD-0204`. Nobody was promised an answer, and a mention always gets one, without screening.
- **The prompt came before its eval cases (AG-E1, AG-E3, AG-P3).** They come with #151. Until then the agent stays in a private test channel.
- **A try again after HTTP 408 (AG-M8 names 429, 5xx and timeouts).** We read 408 as the server's timeout.
- **One exception for every failure of a screening.** The Architecture Standards ask for separate client, server and response exceptions. Here each one ends in the same silence, and the log keeps the cause.
- **The line on joining a channel is posted again after a failure, without a look first.** ADR-0004 allows another try for a reply only after a look in the thread. This line has no thread, and the worst case is that it appears twice.

Every screened message, with the earlier messages of its thread, goes to TypeSafe, a second company beside Anthropic. People are sent as numbers. A new message in which code finds a secret or personal data is not sent; the earlier messages are not checked. TypeSafe says it does not train on requests. We found no statement on how long it keeps those of a standard account.

## Considered options

- **`claude-haiku-5-5`, built in #148.** No second company, and the platform's advisors apply. It stays the second choice when Jev misses a bar in #151.
- **Haiku as the fallback for Jev.** An outage would then not stop the screening. Rejected for now: two models with two ideas of what a question is, for a case that a mention already covers.
- **No screening, mentions only.** This is what the agent does without `TYPESAFE_API_KEY`.

## Consequences

- When TypeSafe is down, questions without a mention go unanswered, and the channel is not told.
- Before the agent joins a channel where people write private things, the owner reads TypeSafe's legal page.
- The daily cap of #153 has to count screening itself, since the platform's budget does not.
