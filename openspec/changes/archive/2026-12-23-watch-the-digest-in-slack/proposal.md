# Proposal

## Why

The news desk can send digests to Slack (#346 to #349), but the local stack gives it no Slack settings and only the fixture days, and nobody would notice if the messages stopped. Issue #350 (spec #341) closes both gaps. The choices are Claude's recommendations (ADR-0002, proposed); the owner has not confirmed them.

## What Changes

- The stack passes the news desk's two Slack tokens, its channel and the folder of a corpus. All are optional.
- Two metrics: digest messages by who started them and how they ended, and the time of the last daily message.
- The dashboard gets a row for the news desk, and an alert fires when no daily message went out for 3 days while Slack is on.
- The README says how to set it up, step by step.

## Capabilities

### New Capabilities

- `newsdesk-digest-metrics`: what the news desk measures about its digest messages.

### Modified Capabilities

- `local-stack`: the news desk reads a corpus of the owner's choice and may be connected to Slack.
- `agent-dashboard`: one more alert.

## Impact

- `compose.yaml`, `observability/grafana`, `agents/newsdesk`, the tests that keep them in step, and the READMEs.
- No prompt, variant, eval or recording changes, and no paid call.
