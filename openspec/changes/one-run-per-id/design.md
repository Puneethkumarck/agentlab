## Context

The platform's store already has a lease for the news desk (platform ADR-0004), but this variant uses the library's store (agent ADR-0004). LangGraph4j 1.9.15 inserts a step in one transaction and calls a protected method with its connection, which a subclass can override.

## Goals / Non-Goals

**Goals:** two runs never share an ID, on any number of instances, and no ID stays stuck.

**Non-Goals:** waiting for the running request, or giving both callers its answer. Ending a run whose client went away.

## Decisions

**Two columns in `saved_run`:** `held_by`, a random value for each request, and `held_until`. The run ID cannot be the holder, because a resumed run keeps it. All times are the database's, so the clocks of the instances do not matter.

**Taking an ID is one conditional statement.** It succeeds when the run has no outcome and is not held. A new run is inserted, and a conflict means that somebody else was faster. Beginning anew deletes the old row only when it belongs to the same question. Whoever fails gets "still running", even when the other has just ended; asking again gives the outcome then.

**The saved state is read after the ID is taken,** or a second instance could go on from a step that is no longer the last.

**The lease is renewed inside the transaction that saves the step,** by overriding the library's insert. When the row is no longer held by this request, the insert fails and the transaction rolls back. Checking before the save instead would leave a gap between the two.

**Length:** the run's timeout and a margin, two minutes by default, as in the platform's store. The timeout is checked between model calls, so a call can outlast it.

**Freed at every end:** outcome, time stop and failure. When freeing fails, it is logged and the lease runs out by itself.

**The handler refuses a held ID as well,** from what it reads first, so that an ordinary second request starts no run and counts as no failed run in the metrics. The statement above decides when two arrive together.

**409 for both codes:** the request is well formed and clashes with what is stored, as in the news desk.

## Risks / Trade-offs

- After a crash the ID stays held for up to four minutes → said in `ERRORS.md`; the margin is a setting.
- A step whose model calls take longer than the lease (retries and the second model included) can lose its ID when the same request comes again. The model is then paid twice for that step, and the slow run ends with the refusal; no steps mix. The platform's store has the same limit.
- An expired lease that nobody took over is renewed by the next save. Only one run uses the ID then, so nothing can mix.
- "Still going" can be said of a run that ended, or began anew with other versions, a moment ago. Asking again gives the right answer.
- A run that was taken over is refused inside the library, which logs the refusal as an error with its stack trace.
- The library's update of a step that is already saved (`updateState`, or a `put` with a checkpoint ID) does not pass the override. Nothing uses it; #315 must not.
- The override depends on a protected method of the library → a test with two instances fails when an upgrade stops calling it.
