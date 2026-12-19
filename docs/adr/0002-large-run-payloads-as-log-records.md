# Large run payloads go to log records, referenced from their span

AG-O2 says large payloads (prompts, tool results, model replies) are stored by reference, not inline in span attributes. AG-C1 says a stateless agent with no store of its own, such as agent 1, keeps its full run history in the run's trace. Agent 1 has no store: its local stack is the agent and Grafana LGTM (#13), and Postgres arrives with a later agent. This decides where a large payload goes and what the span's reference points at.

## Decision

Each large payload is written as an OpenTelemetry log record (an event) in the same trace and span context as the span it belongs to, and exported to Loki with the rest of the run's logs. The span carries a reference attribute naming the record (its ID and its size in bytes), so Grafana links span to record and record to span by trace and span ID.

- What counts as large, and the reference attribute's name, are set in the design of #12. The GenAI semantic conventions have no standard reference attribute yet; when they define one, we switch to it.
- Payloads are masked before they are written, by the guard's PII masker (AG-G6), the same masker the span attributes use.
- Agent 1's stored run history (AG-C1) is its trace together with the log records the trace references. Where AG-C1 says "trace", read "trace and its referenced log records" for agents without a store of their own.
- An agent may withhold a part of a message that must not be stored; its record then holds a note in that place. The team Slack agent does so with the earlier messages of a thread, which it reads again from Slack for each question (decided by the owner on 2026-12-19, #144). For those runs AG-C1's full history lacks the thread, and looking into a wrong answer means reading it in Slack.
- Retention is Loki's. Local development keeps Loki's default; a later agent that needs longer history moves it to its own store.

## Why

The OpenTelemetry GenAI semantic conventions (Development status) allow content on span attributes, on events (log records) tied to the span, or in external storage with a reference on the span. They recommend external storage in production where volume or sensitive data is a concern, but have not yet defined how the reference is recorded. Log records in Loki follow the conventions' event path, need nothing beyond the planned LGTM stack, and keep the history in one observability backend that Grafana already correlates.

## Considered options

- **An object store (MinIO, later S3), with the object key on the span.** The conventions' named production pattern, and it allows separate access control over prompt content. Rejected for now: it adds a service and a client, and splits the history across two systems. Revisit when a deployed agent needs separate access control or long retention.
- **Truncate in place.** Keep a masked payload cut to a few kilobytes on the span, with its full size and a hash. Rejected: the full payload is lost, which breaks AG-C1's full run history.

## Consequences

- An investigation that needs a full prompt or reply reads Loki, not only Tempo.
- A log record and its span can be sampled differently; #12's design keeps payload records for every run that keeps its trace.
