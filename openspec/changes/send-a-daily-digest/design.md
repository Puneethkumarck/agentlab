# Design

## Context

`DigestMessageHandler` posts the digest message of a day and records it before it is sent. `NewestNewsDay` finds the newest day for a command. The regulation assistant's `DeleteOldRunsJob` is the pattern for a scheduled job here.

## Decisions

**The job holds no logic.** `SendDailyDigestJob` calls `DailyDigestHandler`, which does nothing when Slack is not set up or it is before 07:00 UTC, and otherwise sends at most one day. The settings are under `application.schedule.sendDailyDigest`.

**Oldest first, one for each run.** After a pause the days come in order and 30 minutes apart, not all at once.

**A day counts as sent** when a digest message of it is being sent, was sent, or has an unknown outcome, whoever started it. A refused one does not count: Slack certainly has nothing.

**Three things keep a day from being sent twice by itself:** a ShedLock lock for 10 minutes, so one instance runs the job; an insert that writes the row only when the day has no message that counts, right before sending; and a unique index on the news day for such rows of the job. The index holds even when a run outlasts the lock. *Alternative:* the lock alone. Rejected: a run that hangs for more than 10 minutes would let a second one in.

**`RecentNewsDays` replaces `NewestNewsDay`,** since both the command and the job need the same days, from either end.

**The log of a refused or unknown message moves to `DigestMessageHandler`,** so that the job and the command write the same line.

## Risks

- [Someone types `/digest` while the job is sending the same day] → the job checks right before it sends; within that instant both may post, which costs a second message and nothing else.
- [First start with Slack] → up to 4 past days arrive, 30 minutes apart. Accepted in the spec.
- [The lock and the index live in Postgres] → without it the job does nothing, and the stored digests are gone too.
