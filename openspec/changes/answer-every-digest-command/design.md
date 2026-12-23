# Design

## Context

`DigestCommandListener` checks the command and answers at once; `DigestCommandHandler` works in the background and tells the person what went wrong. `DigestHandler` already tells days apart and returns the gaps, which the message drops.

## Decisions

**The newest day is looked for in the background, newest first:** the 4 UTC days before today, and the first that is complete or partial is taken. The note says "the newest digest", since reading the corpus should not delay it. The days back are a setting that #348 uses too. *Alternative:* ask the use case for each day and catch its refusals. Rejected: the news day's state says it without a run.

**What counts as a request:** a command in the news channel with a date or without one, whatever comes of it. One in another channel, or with text that is not a date, starts nothing and is not counted.

**One row per UTC day holds the count.** One statement adds 1 only while the count is below the limit, so two requests at once, or two instances, cannot pass it, and a restart loses nothing. When the count cannot be read, nothing starts and the person is told. *Alternative:* count the rows of `digest_message`. Rejected: a request that posted nothing has none. *Alternative:* a row per request. Rejected: nobody needs more than the number.

**A digest message is one of two kinds:** a digest, or "no news", which is one line. Both name the feeds with a gap, because "no news" from half the feeds is not the same as no news. Later tickets add the daily lines as further kinds.

**The advice depends on the ending:**

| Ending | Advice |
| --- | --- |
| Not captured, too many gaps | Try another day |
| Not ready, still being built | Ask again later, in a few minutes |
| Timeout, model unavailable | Ask again in a few minutes; it goes on where it stopped |
| Invalid answer, step limit, budget | Ask again |
| Guard tripped, model refused | Asking again will probably end the same way; try another day |

**The movable clock goes to `platform-test`.** The team Slack agent and the study coach each have a copy; a third would be one too many.

## Risks

- [Twenty free requests for stored digests use up the day] → accepted in the spec; the limit is a setting.
- [The gaps make a message longer] → one more section, at most 43 of 50 blocks.
