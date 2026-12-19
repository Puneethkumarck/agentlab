## 1. Platform

- [ ] 1.1 `PiiDetector` finds `github_pat_`, `xapp-`, Slack webhook addresses and private keys
- [ ] 1.2 `ToolErrorProcessor` logs no message

## 2. Replies

- [ ] 2.1 `ReplyWriter`: one reply per cause, and `MentionHandler` picks it for an exception
- [ ] 2.2 GitHub failures noted on the run; log code `AGL-RPD-0203`
- [ ] 2.3 Business tests: steps, time, tokens, refusal, fallback, GitHub

## 3. Slack

- [ ] 3.1 The stand-in can post and lose the answer, fail several times, and give `Retry-After`
- [ ] 3.2 Calls tried again; a reply posted once

## 4. Attacks and logs

- [ ] 4.1 Prompt v4 and the guard against copying the prompt
- [ ] 4.2 Business tests with a model that obeys: an issue, a file, a thread, a request for the prompt or a token
- [ ] 4.3 Log masking; a test that no text reaches the log
- [ ] 4.4 `THREAT-MODEL.md`, `ERRORS.md`, README
