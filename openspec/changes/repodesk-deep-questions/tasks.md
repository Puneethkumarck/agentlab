## 1. Finish notice

- [x] 1.1 `RunBudgetTest`: the token counts of the run above, and the moved rows; then `RunBudget`
- [x] 1.2 `FinishNoticeAdvisorTest`: a first notice with fewer than three steps left allows no look-ups; then `FinishNoticeAdvisor`
- [x] 1.3 `RunLimitsBusinessTest` follows the new rule

## 2. Answer check

- [x] 2.1 `AnswerValidatorTest`: at and just over the accepted length for words, sentence and missing part; then `AnswerValidator`
- [x] 2.2 Business test: an answer slightly too long is posted without a repair

## 3. GitHub

- [x] 3.1 `GitHubMcpCallsTest`: rate limit and refused access are different failures; then `GitHubRateLimitException`, its rule and `AGL-RPD-0110`
- [x] 3.2 Business test: the model gets the new code and fix after a rate limit
- [x] 3.3 Business tests and `ReplyWriterTest`: limit reply after a GitHub failure, missing part named after a GitHub failure

## 4. Settings, prompt and docs

- [x] 4.1 Token budget 800,000, prompt v12, eval case `broad-1` with its key
- [x] 4.2 README, ERRORS.md, CONTEXT.md, comments in `application.yml`

## 5. Paid checks (at most $3)

- [ ] 5.1 After the review: the answer eval once, then the deep question in the test channel after the merge
