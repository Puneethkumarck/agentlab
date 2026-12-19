## Why

The news desk can build a news day but cannot answer with it. This change adds the first digest, end to end: one request, one model call, one validated and cited digest (#93). The baseline is what the five workflow variants are measured against, and its shell, rules and prompts are what they reuse.

## What Changes

- `POST /v1/digests` takes a date and an optional variant and returns the outcome, the run ID, the day's feeds with a gap and, when answered, up to 10 cited stories. A day that cannot be asked for and an unknown variant are request errors, before any model call.
- The **baseline** variant: one stage call through `StageCaller`, checked by code, repaired once.
- The relevance rule and the ranking rule are versioned prompts of their own, shared by every variant.
- The news desk gets its model wiring, guards, telemetry, error codes and masking from the platform, and one options factory that holds the caching rule for every variant.
- **Platform:** a stage call names its stage and input in two request headers, so #92 can match recordings by them; the chat span carries the stage, and the run span and summary the variant.
- Two fixture days: a busy one with more than 10 in-scope stories and a quiet one with items but nothing in scope.
- docker compose runs the news desk on the fixture days.
- `:agents:newsdesk:recordModelReplies`. The owner records after the hand-off; the business tests that replay the recordings follow.

Not in this change: other variants, `fresh`, `resumedFrom`, checkpoints and stored digests, matching recordings by content (#92), the eval.

## Capabilities

### New Capabilities

- `newsdesk-digest-api`: the HTTP contract, request errors, run outcomes and limits.
- `newsdesk-digest-rules`: what a valid digest is, the shared rules, the baseline stage, fencing and caching.
- `newsdesk-recorded-replies`: the recorded scenarios, the recorder's check and the replay.

### Modified Capabilities

- `platform-stage-output`: a stage call carries its stage and input.
- `run-observability`: the variant on the run span and summary, the stage on the chat span.
- `local-stack`: the news desk joins the stack.

## Impact

- `platform-core`: `stage`, `telemetry`. The added parts leave agent 1's requests, spans and summaries as they are.
- `agents/newsdesk`: web, model and telemetry dependencies; new `digest` domain package, controller, engine; prompts, `ERRORS.md`, `Dockerfile`, `README.md`, `THREAT-MODEL.md`.
- `agents/research`: only `LocalStackComposeTest`, which lists the stack's services.
- `compose.yaml`, and the recording line in `harness.md`. `AGENTS.md` already names `recordModelReplies`, so its key rule stays as it is.
