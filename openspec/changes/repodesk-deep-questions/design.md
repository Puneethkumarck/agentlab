## Context

Tokens used after each step of run `bb87a115`, with a budget of 400,000:

| After step | 10 | 11 | 12 | 13 | 14 | 15 |
| --- | --- | --- | --- | --- | --- | --- |
| Tokens | 211,430 | 251,148 | 291,850 | 335,119 | 379,093 | 423,349 |
| Steps that fit (estimate) | 4.5 | 3.3 | 2.2 | 1.3 | | |

The notice needs at most 3, so it came after step 12. Look-ups (13), answer (14) and correction (15) ended over the budget.

## Decisions

1. **Trigger below 4 instead of at most 3.** With this run the first notice comes after step 11, and look-ups, answer and correction end at 379,093. For steps nothing changes, they are whole numbers.
2. **The first notice allows look-ups only when three steps fit.** The estimate can fall by more than one in a step with several large results. Then the later notice, which allows none, comes first. `RunBudget.fitsALookUp` says it; `fitsOneMoreStepOnly` stays for the words "the last one".
3. **800,000 tokens.** The requests of today's long runs grew by 2,000 to 4,000 tokens a step, from 7,000. At 5,000 a step, 16 steps use 16 x 7,000 + 120 x 5,000 = 712,000. Counting cached tokens at their price was the alternative; it would make the budget a second cost limit that no reader can check against a trace. Cost: about $0.60 for a run that uses all steps with caching at work. If every token were written to the cache and none read, $4. The daily cap of $20 stays.
4. **Lengths.** An answer may have 300 words instead of 180 (the owner's number). The prompt still asks for about 120, so this only stops refusals. A sentence and a missing part may be a fifth over their limits: 30 words and 240 characters. A refusal names 25 and 200. Tables keep their limits, since Slack's layout depends on them. The first eval of v12 failed four answers of 182 to 192 words, because the grader still had 180. The owner decided that the grader accepts what the agent accepts, 300, and that a question no run can answer passes without a look-up. An answer with a table is now split into sections, since Slack allows 3,000 characters in one.
5. **Rate limit: `GitHubRateLimitException`.** `ToolErrorRules` matches by class. GitHub's message names the wait ("Retry after 35s"); without one the fix says a minute. The fix says "this tool", since any call can be limited. In this run reads went on while searches were refused: GitHub limits code search on its own, to 10 a minute.
6. **Which reply.** `STEP_LIMIT` and `BUDGET_EXHAUSTED` get the limit reply, and a "not found" given after a finish notice stays one, also after a failed call. Both only when the run read something: with a broken token nothing is read, and GitHub is the cause. `TIMEOUT` and `STAGNATED` keep the GitHub reply after a GitHub failure: its retries use up the time, and a model that repeats a failing call stagnates because of it.
7. **Missing part after a GitHub failure.** `AnswerRun.Unread` carries it when the model gave one. The reply still does not say "not found".
8. **Facts in a "not found" are a matter of the prompt.** Code cannot tell a made-up count from the number of an issue. The eval case asks the too broad question and forbids a count.

## Not changed

The too broad request without a mention was screened as "ignore". With a mention it gets a reply that asks for a smaller question. Screening labels an order of that size as work, not as a question, so it stays.

## Risks

- Longer answers are posted: at most 300 words.
- A run can cost more: see decision 3.
- The recordings were made with earlier prompts. They replay by scenario and are refreshed by the owner.
