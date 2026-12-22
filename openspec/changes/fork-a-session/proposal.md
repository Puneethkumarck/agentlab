# Proposal

## Why

A learner took a wrong turn in a session, or wants to try another question from an earlier point (issue #271, spec #266). A session's log is append-only, so nothing in it can be undone.

## What Changes

- A learner forks a session after one of its turns. The fork is a new session with copies of the turns up to there. It names the session and the turn it came from, and is the learner's open session.
- The session that was open until then is closed.
- The first session keeps all its turns.

Out of scope: memories (#272) and reviews (#275), which a fork will not change.

## Capabilities

### Modified Capabilities
- `coach-sessions`: forks.

## Impact

- `agents/coach`: one endpoint, one error code, two columns in `learner_session`.
