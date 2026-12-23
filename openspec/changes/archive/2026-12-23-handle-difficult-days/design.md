# Design

## Context

`DailyDigestHandler` sends the oldest recent day without a digest message. A failure leaves no trace, so the same day is picked again.

## Decisions

**A table of its own holds the attempts:** one row for each news day, raised in one statement. *Alternative:* a status in `digest_message`. Rejected: every status but `REFUSED` counts as sent there, and a failed run has no message.

**Given up is a fact in that table,** the count at the limit. It does not depend on Slack taking the line, since what refused the digest will often refuse the line too. The line is posted once, right after the last attempt. For a day with too many gaps it is the line about the gaps once more, since asking for such a day does not help. If the news desk stops in between, the line is lost and the day stays given up.

**What counts as an attempt:** a run without a digest, an unavailable model, a message Slack refused (the line about too many gaps included), and any failure nobody foresaw, because it may have cost a run. Not counted: a day that is not captured or not ready, an unreadable corpus, a digest being built, and a message with an unknown outcome, which counts as sent.

**Lines are digest messages.** Too many gaps and given up are two more kinds of `DigestMessage`, recorded and guarded like the others, so each is sent once. They have no run, so `run_id` may be empty. The command does not look at the record, so a day that was given up can still be asked for.

**An unreadable corpus skips the day, not the run of the job.** A capture being written breaks only the days that need it.

## Risks

- [The model is out for more than 2 hours] → the day is given up, with a line that says how to ask for it. Accepted in the spec.
- [First start with Slack] → up to 4 lines or digests, 30 minutes apart.
