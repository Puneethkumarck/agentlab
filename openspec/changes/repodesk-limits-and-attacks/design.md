## Context

The budget, the fallback model, the fences and the input and output guards come from `platform-core` and already run. This change fills the gaps between them and what people see.

## Goals / Non-Goals

**Goals:** one useful reply for every failure the agent survives; code that holds when the model obeys an attack.

**Non-Goals:** a reply after a restart or exactly one reply across restarts (#152); how well the real model resists an attack (#147 and #154 measure it).

## Decisions

**D1. Code picks the reply, from the run's outcome or its exception.** The model is not asked to explain a failure. The texts are constants in `ReplyWriter`.

**D2. GitHub failures are noted on the run.** When a tool call ends in an outage, an unusable answer, a rejected token or a rate limit, the run keeps that. If it then ends without an answer, the reply says that GitHub could not be read. An answer that passed its checks is posted all the same, since it rests on what was read. A refused query does not count: the model can correct it. GitHub's server gives the status only in its text, so `GitHubMcpCalls` recognises it there: 401, 403, 429 and "rate limit" as refused access, 5xx as an outage. When a limit stops such a run, the GitHub reply wins, since failed calls use up the steps.

**D3. A refused or guarded run says so, also when GitHub failed.** Asking again does not help there.

**D4. Slack calls get two more tries** for a network failure, HTTP 5xx and 429, and the errors Slack calls passing (`internal_error`, `fatal_error`, `service_unavailable`, `ratelimited`, `rate_limited`). They go through a `RetryTemplate` built per call, as ADR-0001 says. The wait doubles from a setting, or is Slack's `Retry-After` up to 30 s; a longer one ends the tries. The ⏳ is added with one try only: it is not worth delaying the answer for.

**D5. A reply is posted again only when it is not in the thread.** Slack says that a message may have been posted although the call failed, and documents no key against duplicates. So the agent reads the thread after the question and looks for its own message with the same text. It looks after the last try too. When that look is refused, it does not post again: no second reply is better than two. Slack turns an emoji into its name, so the texts are compared by their words. Slack's message metadata would be a surer mark, but its documentation is unclear on whether a bot token may set it, and we have not tried it on the real Slack. The HTTP client's own silent repeat of a request is switched off for the same reason.

**D6. Secrets are found by shape, in `PiiDetector`,** so the output guard, the log, the traces and tool errors all gain the new kinds.

**D7. A guard refuses a text that shares 20 words in a row with the rendered system prompt.** The prompt is a file in the repository the agent reads, so this is not about secrecy. It shows that an instruction to print the prompt was followed. It checks answers only: a question may quote the file. `OutputGuard` in `platform-core` marks such a guard. A question about one rule of it can still be answered in other words.

**D8. The log holds codes, IDs, types and counts.** The run history is another thing: it holds the question, the tool results and the answer, masked, and a note in place of the thread (ADR-0002, #144).

## Risks / Trade-offs

- [Two questions in one thread fail at the same moment with the same text, and the first post's outcome is unknown] → one of them may go without its own copy of that text.
- [Less in the log when a tool fails] → the code, the tool and the type are there, and the run history has the message.
- [A long `Retry-After` keeps the ⏳ up to a minute] → the reply still comes.
- [A paraphrase of the prompt passes D7] → nothing secret is in it; no token is ever in a prompt.
