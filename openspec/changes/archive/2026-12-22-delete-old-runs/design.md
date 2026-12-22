## Context

`saved_run` has `begun_at` and the lease of #312. The library's tables hang from it by foreign keys that cascade, so one delete removes a whole run. The library's fourth table, `lg4jthreadtag`, stays empty: it is written only when a run is released, which this agent turned off.

## Goals / Non-Goals

**Goals:** no question stays in the database longer than the setting and one day, with no care by the owner.

**Non-Goals:** deleting a run on request, and the payload records in the logs, which hold questions too and stay as long as Loki keeps them (platform ADR-0002). The README says so.

## Decisions

**Age counts from `begun_at`,** not from the last step, so going on with a run does not keep its question longer. A run that starts anew begins again.

**One conditional delete,** by the database's clock, as for the lease. The issue's parent planned a clock set by the test; the tests make rows old instead, so there is one clock.

**In every variant.** Switching back to `graph` must not keep the questions that `langgraph` saved.

**A job as the standards describe it:** `@Scheduled` with its delays as settings, and ShedLock, so that one instance cleans up at a time. The delete would be right without the lock, but two at once could wait for each other's rows in a different order. ShedLock's table is in the agent's schema and uses the database's time.

**A day of grace after a lease that ran out.** An old run that was resumed can outlast its lease in one slow step. Deleting it then would lose the replies it has paid for.

**On the scheduler's thread.** A failure is logged and tried again a day later; it does not stop the start.

**1 to 3,650 days.** 0 would delete a run right after it stopped. The upper end catches a slip of the keyboard.

## Risks / Trade-offs

- A run stopped 30 days ago can be deleted between a client's request and its going on → the client gets "still going" once, and starts anew when it asks again.
- An instance that starts within 10 minutes of a crash in the middle of a clean-up finds the lock taken and looks again a day later → a run can stay up to two days longer.
- One statement deletes all old runs; one that took over 60 seconds would fail each day → far from today's numbers, and the failure is logged as an error.
- `lg4jthreadtag` has no foreign key to `saved_run`; a test fails when a run writes to it.
- An agent that is down deletes nothing → it does so when it starts.
