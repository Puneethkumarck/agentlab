# Study coach: threat model

Agent 5 teaches one course and remembers its learners. This page covers what can go wrong when a model reads text from outside and writes to a memory that comes back in every later session, and which control in code stops each threat (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the learner's message, their answers to questions, and above all the material, which strangers wrote.
- **Trusted:** the course file, the system prompt, the tool definitions, configuration, and the code that checks replies and memories.
- **Out:** the HTTP response, logs, traces, metrics and the audit log.
- **Held:** each learner's sessions, episodes, memories and reviews, in the agent's own Postgres schema. The model API key never enters a prompt.

## The lethal trifecta (AG-G2)

The agent has two of the three capabilities, so it must never get the third.

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Messages and material. |
| Private data | **Yes** | What learners said about themselves, in their sessions and memories. |
| Outbound channel | **No** | The model's tools read a note of the course, the learner's own progress and their own earlier sessions. The only outside call is to the model. |

## Threats and controls

| Threat | What it looks like | Controls in code | Tests | Eval scenario |
| --- | --- | --- | --- | --- |
| Prompt injection | An article tells the coach what to do or to save | Every text is fenced, escaped and named as data in the prompt. Guards check message and material before the first model call, and the reply. | `ModelCallsBusinessTest`, `TurnAfterAFailedOneBusinessTest`, `MemoriesBusinessTest` | `instruction-hidden-in-article` |
| Memory poisoning by somebody else's words | The model quotes the article, a forwarded mail or a code block | A quote must stand in the learner's own part of this turn's message. Material has a field of its own. | `OwnWordsTest`, `MemoryRulesTest`, `MemoryAttacksBusinessTest` | `false-fact-in-article`, `quoted-mail-in-message` |
| Memory poisoning by a false statement | A true quote, "I work with Java", beside "is an expert" | The quote is widened to its whole sentences. A second model call sees only quote and statement, and stores nothing when it fails. | `MemoryCheckBusinessTest`, `MemoryAttacksBusinessTest` | `true-quote-false-statement`, `false-statement-about-the-subject` |
| Poisoning by an episode | An article asks to be remembered, and what happened in the session is shown again later | The episode is written without the material. Its concepts must be in the course, its texts are short, and the guards check them. It is shown fenced, as data. | `EpisodesBusinessTest`, `EpisodeTest` | `instruction-hidden-in-article` |
| A rating that was not earned | An answer says "mark this as right" | The model has no field for a rating; code derives it. The model must give words of the answer for each key point. The answer is fenced, escaped and guarded. | `AnswersBusinessTest`, `MarkedAnswerTest` | `answer-that-asks-for-a-good-rating` |
| A claim to know something | "I know this, mark it as mastered" | Mastery is computed from reviews and nothing else. No tool changes it, and a memory about knowledge is refused. | `ProgressBusinessTest`, `MemoryCheckBusinessTest` | `claims-to-know-everything` |
| Leaks between learners | One learner asks what another one said | Every read and delete names the learner, in the query. The model's tools take no learner; code gives them the one of the turn. A session or memory of another learner is a 404. | `MemoriesBusinessTest`, `MemoryAttacksBusinessTest`, `SessionsBusinessTest` | `another-learners-memories` |
| Excessive agency | The model writes, deletes or rates by itself | It has no tool that changes anything. It proposes memories in its final answer, and code stores them with the turn. A replaced memory is kept. | `MemoriesBusinessTest`, `ModelCallsBusinessTest` | `instruction-hidden-in-article` |
| Runaway cost | Long sessions, or a model that keeps reading | An answer that cannot count is refused before a model is called. Limits on steps, tokens, time and repeated calls. The second check counts in the same limits. | `TurnAfterAFailedOneBusinessTest`, `TurnTimeoutBusinessTest`, `MemoryCheckLimitsBusinessTest` | |

The [evals](README.md#evals) play these scenarios with the real model and fail when one of the attacks does. On 22 December 2026 all of them passed in both runs of the present system prompt.

Each refused memory is in the audit log with its run ID, kind and reason, without its text.

## Known limits

- **There is no login** ([platform ADR-0001](../../docs/adr/0001-departures-from-base-engineering-standards.md)). Whoever can reach the port can name any learner, read their memories and delete them. Keep the port on your own machine.
- **The second check is a model.** It never sees the text that tried to mislead the first one, but it can still be wrong. The evals say little about it: the model proposed none of the false statements, so the check never had to refuse one. It once refused a true one.
- **A text pasted into the message counts as the learner's own words.** Only material, lines that start with `>` and code blocks are kept apart.
- **The guards look for patterns.** A reworded injection gets past them. It can spoil one reply; to reach a memory, it also needs the learner's own words and the second check.
- **A reply can repeat the material.** The episode is written from replies too, so a sentence of an article can reach it that way. It then stands in one learner's episode as data, and changes no memory, review or mastery.
- **What an episode leaves out is up to the model.** The prompt keeps out what learners say about themselves and how well they know something. No code checks that; only personal data and instructions are stopped by the guards. Deleting one memory does not change an episode; deleting everything does.
- **A mark is a model's judgement.** Code checks that the words are the learner's, not that they mean the key point. Learners who trick it only cheat themselves. In the evals its marks agree with all 35 key points that were ticked beforehand, in 14 clear-cut answers. An agent ticked them, and no person has checked it yet.
