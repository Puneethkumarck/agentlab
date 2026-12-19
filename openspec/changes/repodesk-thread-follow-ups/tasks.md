## 1. Thread in the domain

- [ ] 1.1 `ThreadExcerpt` with its test: names, first and newest kept, long message shortened, count of those left out
- [ ] 1.2 `Question` with asker and thread; `MentionHandler` reads the thread for a message in one, and replies when that fails

## 2. Slack

- [ ] 2.1 Stand-in Slack: threads in the form of `conversations.replies`, pages, `auth.test`
- [ ] 2.2 `SlackChannelAdapter.thread` with its integration test: pages, own replies, other bots, mentions and links in a text, failures

## 3. Prompts

- [ ] 3.1 Prompts `repodesk-system` v3, `repodesk-question` v3 and `repodesk-thread` v1, filled in one pass; setting `repodesk.thread.max-chars`

## 4. The whole path

- [ ] 4.1 Business tests for the scenarios of the delta, traces and logs included
- [ ] 4.2 README (scopes, settings, how a thread is read, size sum) and ERRORS.md
