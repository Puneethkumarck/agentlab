## 1. The platform

- [x] 1.1 Tests, then code: a tool loop starts with steps, tokens, last step and fallback model carried over; an answer keeps whether its repair is used

## 2. What a run knows

- [x] 2.1 Tests, then code: given provisions and shown texts as plain values, and back
- [x] 2.2 Tests, then code: the run's state and its outcome as JSON, and back

## 3. Saving

- [x] 3.1 The library, the migration and the schema of the connections; every existing test of `langgraph` and of search passes with saving on
- [x] 3.2 Business tests, then code: saved under the run ID after each step; nothing saved of a refused question or by another variant; the library creates no table

## 4. Going on

- [x] 4.1 Business tests, then code: goes on after an unavailable model, a crash, a late reply and a reminder, on a freshly started agent
- [x] 4.2 Business tests, then code: citations, outside acts, steps and the repair carried over; an ended run gives its outcome; another version starts anew
- [x] 4.3 Tests, then code: `savedRunId` in the API and its three refusals; eval runs send none

## 5. Documents

- [x] 5.1 README, `ERRORS.md`, the comment in `application.yml`
