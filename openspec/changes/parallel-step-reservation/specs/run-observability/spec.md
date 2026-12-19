## MODIFIED Requirements

### Requirement: Payloads kept as referenced log records
Each model call's prompt messages and its reply, and each tool call's result as the tool returned it, SHALL be written as an OpenTelemetry log record in the context of its span, with PII masked, and the span SHALL carry the record's ID and size in bytes (ADR 0002, AG-O2). For a tool loop the prompt messages SHALL be the new ones: the whole prompt on the run's first call, then only the messages appended since its previous call. For a workflow run they SHALL be the call's whole prompt, on every call.

#### Scenario: Tool result recorded
- **WHEN** a tool returns a result during a run
- **THEN** a log record holding that result shares the tool span's trace and span IDs, and the tool span's reference attribute names that record's ID and size

#### Scenario: History recorded once
- **WHEN** a tool loop makes two model calls
- **THEN** the second call's record holds only the messages added after the first call, plus its reply

#### Scenario: PII masked in payloads
- **WHEN** a model call's messages hold an e-mail address
- **THEN** the call's log record holds the masked form, not the address

#### Scenario: Workflow calls recorded whole
- **WHEN** a workflow run makes several model calls, in parallel or one after another, some with the same prompt
- **THEN** each call's record holds that call's whole prompt and its own reply
