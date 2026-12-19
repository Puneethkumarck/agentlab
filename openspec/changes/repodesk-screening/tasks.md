## 1. Settings and the decision model

- [x] 1.1 The agent starts without a TypeSafe key, warns once and has no screener; the key never shows in the settings or in a test's environment
- [x] 1.2 `repodesk-screening/v1`: the question and its three options
- [x] 1.3 The TypeSafe adapter: request shape, decision, guard, failures, retries, timeout, span and cost, against a stub

## 2. Messages in the channel

- [x] 2.1 `QuestionReplier` taken out of `MentionHandler`, behaviour unchanged
- [x] 2.2 Messages are mapped, filtered by code and screened; an answer is posted, everything else is silent
- [x] 2.3 A mention that arrives as two events gets one reply and no screening
- [x] 2.4 The line on joining a channel

## 3. At the channel

- [x] 3.1 Business tests for each scenario, the log at debug level and the trace included

## 4. Documents

- [x] 4.1 README, threat model, error codes, compose file and the agent's glossary
