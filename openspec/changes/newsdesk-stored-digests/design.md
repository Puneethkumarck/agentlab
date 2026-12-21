## Context

`WorkflowDigestAdapter` knows the request key, whether the run used the fallback model, and when the hold on the key ends. `DigestHandler` adds the feeds with a gap from the news day, for each request.

## Goals / Non-Goals

**Goals:** the same request is free and instant the second time; never a digest of an older prompt or model.

**Non-Goals:** an expiry, a way to list or delete stored digests, storing for other agents.

## Decisions

**D1. Look up before the claim, and once more after it.** The first look answers at once, also while a fresh run rebuilds the digest. The second closes a gap: a twin may finish between the first look and the claim. The result is saved before the hold is given up, so the second look always sees it.

**D2. Store item numbers, not items.** The row holds the stories with the numbers of their items. The key fixes the day's items, so titles and links are read from the news day. No feed title, link or teaser enters the table.

**D3. The feeds with a gap are not stored.** The handler lists them for each request, as for a new run.

**D4. An empty day is stored too.** It costs no model call either way, but one rule for every "not found" is simpler to explain. It still claims no key.

**D5. A failed save does not lose the digest.** The run was paid for, so the reader gets it and the failure is logged. A failed look-up fails the request, as a failed claim does.

**D6. The editor's verdict is not stored.** Only the run span and the eval use it, and the eval always runs fresh.

**D7. A span of its own.** `RunTelemetry` counts what it finishes, so a returned digest gets the observation `newsdesk.stored.digest`, with attributes named `newsdesk.stored.*`. A search for `agentlab.run.*` finds runs only.

**D8. Boot's Flyway for the news desk's schema.** As in repodesk: location `db/newsdesk`, schema `newsdesk`, history `newsdesk_schema_history`. The platform runs its own Flyway for the checkpoints.

## Risks / Trade-offs

- [A run that outlived its lease can save after a newer one] → both were built from the same key, so either is a right answer; the lease is the timeout plus a margin.
- [Rows stay forever] → one row per request key, a few kilobytes each; the threat model names it.
