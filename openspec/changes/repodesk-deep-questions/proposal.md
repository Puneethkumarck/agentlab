## Why

In the live test of 2026-12-20 a deep question ended without an answer after 15 steps and $0.33 (#208). The finish notice came a step late, the token budget was too small for 16 steps, a rate limit was told as a wrong query, and an honest "not found" was refused for being 15 characters too long. The reply then blamed GitHub. Another reply held a made-up count ("18 ADR files").

## What Changes

- The finish notice comes while fewer than four steps fit, not at three or fewer. A first notice allows a round of look-ups only when three steps fit: the look-ups, the answer and one correction.
- The token budget of a run goes from 400,000 to 800,000.
- A rate limit of GitHub is an error of its own (`AGL-RPD-0110`): do not call this tool until the time named has passed, read known files instead.
- An answer may have 300 words instead of 180. A sentence or a missing part is refused only when it is more than a fifth over its length. The prompt asks for the same lengths as before.
- A run that used up its steps or tokens says so, also when a GitHub call failed on the way. When GitHub failed and the model named what is missing, the reply names it too.
- Prompt v12: a "not found" holds no counts or other facts, and the total of a search counts matching files, not things. Eval cases prove it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `platform-final-answer`: when the model is told to finish, and when look-ups are still allowed.
- `repodesk-answers`: length limits, token budget, rate limit, the reply after a limit or a GitHub failure, facts in a "not found".
- `repodesk-evals`: 300 words, and questions that are too broad pass without a look-up.

## Impact

`platform-core` (`RunBudget`, `FinishNoticeAdvisor`; only `repodesk` uses the notice), `agents/repodesk` (validator, GitHub client, reply writer, prompt, settings, eval cases), README, ERRORS.md. No ADR changes.
