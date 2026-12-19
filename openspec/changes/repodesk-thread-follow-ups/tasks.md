## 1. Thread in the domain

- [x] 1.1 `ThreadExcerpt` with its test: names, first and newest kept, long message shortened, count of those left out
- [x] 1.2 `Question` with asker and thread; `MentionHandler` reads the thread for a message in one, and replies when that fails

## 2. Slack

- [x] 2.1 Stand-in Slack: threads in the form of `conversations.replies`, pages, `auth.test`
- [x] 2.2 `SlackChannelAdapter.thread` with its integration test: pages, own replies, other bots, mentions and links in a text, failures

## 3. Prompts

- [x] 3.1 Prompts `repodesk-system` v3, `repodesk-question` v3 and `repodesk-thread` v1, filled in one pass; setting `repodesk.thread.max-chars`

- [x] 3.2 `PayloadRecorder` leaves out text marked as withheld

## 4. The whole path

- [x] 4.1 Business tests for the scenarios of the delta, traces and logs included
- [x] 4.2 README (scopes, settings, how a thread is read, size sum) and ERRORS.md
