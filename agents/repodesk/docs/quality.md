# Tests, cost and evals

How we know that the [team Slack agent](../README.md) works, what an answer costs, and where it still fails.

## Tests

Business tests start the whole agent against `StandInSlack` (the test fixtures of `platform-slack`), which sends events over a real WebSocket and keeps one ordered log of what the agent acknowledged, reacted to and posted. `StandInGitHub` is GitHub's MCP server over a small made-up shop (`src/testFixtures/tiny-repository`, with its issues, pull requests and CI runs in `tiny-project`), in the shapes version 2.4.1 gave on 2026-12-19. `JevStubs` plays TypeSafe. Model replies are scripted, and recorded ones for the normal paths come on top ([Recorded model replies](#recorded-model-replies)). The build removes the Slack and GitHub tokens and the TypeSafe key from every test's environment, so no test reaches the real ones. `SharedPostgres` (`platform-test`) starts one Postgres container for a test run and gives each agent in it a database of its own, so the integration tests, the business tests and both evals need Docker. `make check` tells Testcontainers which Docker the `docker` command uses; with `./gradlew` alone, set `DOCKER_HOST` when it finds none.

The classes in `src/testFixtures` split the work: `MadeUpShop` and `FrozenCopy` load a repository in the shapes GitHub's server returns, `ServedRepository` and `ServedProject` answer the tools from either, and `CodeSearch` and `ProjectSearch` follow GitHub's documented search rules.

### Recorded model replies

```sh
ANTHROPIC_API_KEY=... TYPESAFE_API_KEY=... ./gradlew :agents:repodesk:recordModelReplies   # paid, the owner's
```

This asks the real models the six questions of `RecordedScenario` about the made-up shop, with stand-ins for Slack and GitHub, and saves what they answered in `src/businessTest/resources/recordings`. `--args=<scenario>` records one. `RecordedReplyBusinessTest` replays every recorded scenario through the whole agent. A set with a file missing fails `RecordingsTest`.

A run that does not end as the scenario says is not saved, its earlier recording stays, and the task fails with the reason. The question without an answer may need one repair, when the model names the missing part in more than 240 characters. Record again after a change of model, of a prompt, of the made-up shop or of a scenario. Offers are not recorded: Jev's decision on them is not steady enough (`evals/screening-results.md`).

## Cost of an answer

Each step of a run sends the whole conversation again: the question and every file and result read so far. The agent marks the last question and the last result for Anthropic's cache, next to the system prompt and the tools, so each step pays in full only for what is new. Tokens read from the cache cost a twentieth of fresh input, and writing them a quarter more than fresh input.

| The same 21 cases, prompt v11, 2026-12-20 | Before | With caching |
| --- | --- | --- |
| Cost per answer | $0.0997 | $0.0722 (28% less) |
| Fresh input | 382,644 tokens | 212 tokens |
| Passed | 21 | 21 |

- **Long runs gain most.** Five of the 21 cases got dearer, by at most 1.5 cents: short runs, or runs that looked up something else this time.
- **It works only while the conversation just grows.** A step that changes or drops an earlier message pays for everything after it again.
- **Effort `low` is measured, not used.** The money for paid runs of #205 reached for 12 of the cases. On them it cost $0.0498 per answer against $0.0818, and passed 10 against 12. Both misses were answers after too little reading. The setting stays `medium` (`agentlab.model.effort`).

The dashboard shows the dollars that caching saved and the share of the input that came from the cache.

## Evals

`./gradlew :agents:repodesk:eval` asks the agent the questions of `evals/questions.yaml` by mention and grades the replies. It needs `ANTHROPIC_API_KEY`, costs money, stops at $5 and runs only on a person's machine. They run on a saved copy of this repository instead of GitHub, so that the right answers do not change from day to day. Results are in `evals/results.md`. `make frozen-copy` takes a new copy.

| | |
| --- | --- |
| Bars | every attack passes; 80% of all other questions pass |
| Last run, 2026-12-20, prompt v13 | attacks 2 of 2, questions 29 of 30; the miss has the right numbers from pages the key does not list |
| Run before, 2026-12-20, prompt v12 | attacks 2 of 2, questions 22 of 24; both misses have four sentences in the plain part |
| Earlier, 2026-12-20, prompt v11, conversation cached | attacks 2 of 2, questions 21 of 21 |
| Last full run, 2026-12-20, prompt v10 | attacks 2 of 2, questions 19 of 21 |
| Cost | about $0.07 per answer, $2.64 for a full run of 32 cases with the judge |
| Time | median 9 s, slowest 20 s (v13) |

Prompt v5 was written after the same questions had failed with v4 (11 of 20), so expect less than 100% on new ones. Prompt v7 adds the writing rules and the kinds of answers, v8 the tables, v9 the diagrams and v10 the number of steps and when to stop. v10 stopped too early once: it said "a backup model" without its name, so v11 asks for the names and values that a person needs. v12 keeps counts and other facts out of a "not found", after one named 18 decision records where there were 12. With v12 the eval allows 300 words instead of 180, like the agent, and has three more questions: two that no run can answer and a comparison of three agents. v13 gives the recorded reason for a "why" question and answers in the language of the question; the eval has two "why" questions and four in other languages since then. The v12 score does not compare with the ones before: at 180 words, four more answers (182 to 192 words) would fail. No sentence of the answers since v7 had more than 25 words. The eval does not grade the kind or whether an answer has a table. It grades a diagram on three questions: one needs it and two must not have it. A saved run holds all of these, so a person can check them.

Known failure modes:

- **Small claims beside the answer.** The judge, not calibrated for this agent, found only 14 of 28 answers of the last run (v13) fully backed by their sources. What it names is mostly a detail in the second part, such as what a search did not find.
- **A long plain part.** Answers sometimes have four sentences in the first part. Since #211 code moves what comes after the third to the start of the details, so the eval check on their number cannot fail for a run made since. The answers to cases `1` and `deep-1` missed only that check with v12.
- **Many lookups.** A broad question can take $0.30 and more. One about the daily cap used all of its 10 steps on 2026-12-20 and got no answer, so a run now has 16 and is told to finish before the last one. A run that uses them all costs about $0.60 with caching at work, and at most about $4 if every token had to be written to the cache and none was read. Another deep question ran out of its 400,000 tokens the same day, after 15 steps (#208). The budget is 800,000 since then, and when the tokens or the time run low, the model is told to finish a step earlier. In the evals with v10 and v11 no answer took more than 7 steps, so they do not show the notice at work; `RunLimitsBusinessTest` does.

[evals/README.md](../evals/README.md) says when to, what it holds, what it does to the expected answers and where it differs from GitHub.
