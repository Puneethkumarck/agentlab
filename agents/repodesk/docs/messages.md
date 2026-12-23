# How a Slack message is handled

What the [team Slack agent](../README.md) does with a message: when it speaks, when it only offers, and what it says when something fails.

## How a message is handled

1. `SlackSocket`, from the shared library `platform-slack`, keeps a Socket Mode connection open and hands each event to `SlackWorkListener`. For a message, `DeliveryHandler` first saves its Slack ID in Postgres. Then `SlackEventListener` acknowledges the event, so Slack does not send it again. A message whose ID is already there is acknowledged and left. When the ID cannot be saved, the event is not acknowledged, and Slack sends it again. See [What it records](running.md#what-it-records).
2. `SlackEventListener` works on each event in a thread of its own, so a slow reply holds up no other message.
3. `DeliveryHandler` leaves out messages from bots, edited messages and direct ones, group ones included. Without a mention it also leaves out those without text and Slack's own notices (a subtype it does not know). `MentionHandler` takes the mentions: `QuestionReplier` adds the ⏳, has the question answered, replies and removes the ⏳ through `SlackChannelAdapter`. A mention without a question is asked for one.
4. `MessageHandler` takes the `message` events. It leaves out messages that mention the agent, which arrive as `app_mention` too. The rest is screened, and `QuestionReplier` answers when the decision is to answer.
5. `OfferHandler` adds 👀 when the decision is to offer, and takes the 👀 among the `reaction_added` events. When anyone but the agent adds 👀 to that message, it reads the message again from Slack, as it stands then, and `QuestionReplier` answers it, once. See [Offers](#offers).
6. `JoinHandler` posts one line when the agent joins a channel: which repository it answers from, that it reads every message, and what its 👀 means. Without a TypeSafe key the line asks for mentions instead. Messages from before are never read, except those of a thread in which someone writes later.
7. `FeedbackHandler` saves 👍 and 👎 on an answer, and removes them. See [Feedback](running.md#feedback).
8. `DailyCap` is asked before each screening and each answer, and `CapNotice` ends what it holds back. See [Daily cap](running.md#daily-cap).

Slack closes a connection every few hours. The agent opens a new one when Slack asks for it, and closes the old one once Slack has greeted the new. It also checks every 5 seconds that the connection is still there. A failed attempt is repeated after 10 seconds, for as long as the agent runs.

## Screening

`JevScreenerAdapter` asks Jev, TypeSafe's decision model, one question with three options: `answer`, `offer` or `ignore`. Jev writes no text; it returns the option and a probability for each. The question is the prompt `repodesk-screening`, the same for every message. The message and its thread are sent apart from it, as the content to judge, cut to `repodesk.thread.max-chars`, with people as numbers instead of their Slack IDs.

- **`offer` adds 👀** and no text. See [Offers](#offers).
- **Before Jev, code looks for secrets, personal data and known attack phrases.** A message that holds one is ignored and not sent, because the answer would be refused anyway. The earlier messages of its thread are not checked.
- **A failure ends in silence**, after at most three tries and about nine seconds, with `AGL-RPD-0204` in the log. Whoever needs an answer can mention the agent.
- **Cost:** a short message is about 750 tokens with the question, so a thousand messages cost about three cents. Each screening is a trace of its own, `repodesk screening`, with `agentlab.screening.decision`, `.cost_usd` and `.answer_probability`. It is not part of the cost of the run that answers.
- **Privacy:** TypeSafe says it does not train on requests. How long a standard account's requests are kept is not on the pages we read (2026-12-19).

How well it decides, on messages mostly drafted by Claude (2026-12-20, `jev-1.16.0`). The set grew with the prompts: 61 messages for v1 and v2, 68 for v3 and 85 for v4, the prompt in use:

| Messages | Bar | Prompt v1 | Prompt v2 | Prompt v3 | Prompt v4 |
| --- | --- | --- | --- | --- | --- |
| To ignore (28, v3: 32, v4: 41) | none answered | 0 answered | 0 answered | 0 answered | 0 answered |
| | at most 1 in 20 gets 👀 | 0 | 0 | 0 | 0 |
| Questions (24, v3: 27, v4: 35) | reported only | 3 missed, 1 got 👀 | 0 missed, 0 got 👀 | 0 missed, 0 got 👀 | 0 missed, 0 got 👀 |
| To offer on (9) | reported only | 4 offered, 3 answered, 2 ignored | 4 offered, 3 answered, 2 ignored | 5 offered, 3 answered, 1 ignored | 4 offered, 3 answered, 2 ignored |

Repeated runs of v2 gave the same decisions. With v1 some decisions were close to even, so they could change from one time to the next: "What happens to a research question if Opus is down?" got 0.60 for `answer` in the eval and an offer in the live channel. v2 gives it 0.89 or more. With v2 "Can you draw how a Slack message becomes an answer in repodesk?" was ignored in the live channel (0.39 for `answer`); v3 says that the form of the answer does not matter and gives it 0.77. On the 85 messages v3 answered one it should have ignored, a request in Hindi to look at a pull request; v4 says that such a request is work, in any language. The prompts were written against these messages, so expect somewhat less on new ones. `./gradlew :agents:repodesk:screeningEval` runs it again ([evals/README.md](../evals/README.md)).

[ADR-0006](adr/0006-messages-are-screened-by-jev-without-a-fallback.md) records why it is Jev, and why there is no fallback.

## Offers

- **Anyone can accept**, with the same emoji, for 24 hours after the offer. Another emoji, or 👀 on a message without an offer, does nothing.
- **One answer per offer**, however many people add 👀. Taking the 👀 away changes nothing.
- **No text is kept.** The agent remembers the IDs of the message and when the offer ends. A message deleted since gets no reply.
- **An open offer survives a restart**, and still ends after 24 hours. A 👀 added while the agent is away counts only if Slack sends it later.
- **Another app that adds 👀 accepts too.** Slack's event does not say whether the user is a bot.
- **After the acceptance every failure gets a reply**, as for a mention.

## When something fails

Every failure of an answer the agent survives ends in one short reply that says what to do next. `ReplyWriter` holds the texts, and code picks one by the cause:

| Cause | The reply asks to |
| --- | --- |
| Steps, time or tokens used up, or the same calls again | ask a smaller question, or name the place to look |
| No answer with valid sources, or the model declined | ask in other words |
| A guard found a secret, personal data or an instruction | ask without it |
| GitHub was away, refused the token or limited the rate, and there is no answer | ask again in a few minutes; it names the missing part when the model did |
| `claude-opus-5-5` and then `claude-sonnet-5-5` failed | ask again in a few minutes |
| The thread cannot be read | ask in a new message |

When a GitHub call failed on the way, a run that used up its steps or tokens still gets the reply for that, and a "not found" given after the model was told to finish stays one. Both hold only when something was read; otherwise GitHub is the cause. Time used up and repeated calls count as GitHub's fault after a failure, since its retries cause both.

GitHub allows only about 10 code searches a minute. When it refuses one for that, the model gets an error of its own (`AGL-RPD-0110`) with the time to wait, and is told to read files it knows instead.

A Slack call that fails for a passing reason gets two more tries. Slack may have posted a reply although the call failed, so before another try the agent looks for it in the thread. When it cannot look, it does not post again. The ⏳ then stays, and the log has the code.
