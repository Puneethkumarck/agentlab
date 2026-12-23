# Tasks

## 1. The library

- [x] 1.1 The stand-in Slack sends a command, keeps the note of an acknowledgement, and takes private replies
- [x] 1.2 Commands reach the listener with an acknowledgement that carries a note; private replies with the failures of any other call; tests against the stand-in
- [x] 1.3 Slack can be optional, with the agent's own names in the log; the team Slack agent's tests pass unchanged

## 2. The record

- [x] 2.1 Migration for `newsdesk.digest_message`; repository with tests for each ending and for rows left behind by a crash; the schema test lists the table

## 3. The message

- [x] 3.1 The blocks of a digest, with unit tests at the bounds, for hostile text and for addresses with `|`, `<`, `>` and other schemes
- [x] 3.2 The news channel's adapter: sent, refused or unknown, tested against the stand-in

## 4. The command

- [x] 4.1 The use case: digest, record, send, record the ending
- [x] 4.2 The listener: note, wrong channel, wrong date, private replies, error codes in the log
- [x] 4.3 Settings, with the variables taken out of every test's environment
- [x] 4.4 Business tests through the stand-in Slack: slow build, asked twice, another channel, hostile summary, server error, rate limit, crash, wrong token, missing settings

## 5. Documents

- [x] 5.1 `ERRORS.md`, `THREAT-MODEL.md` (two legs of AG-G2 at most), `README.md`
- [x] 5.2 The owner's trial (#352) gets what Slack's documentation leaves open
