# Proposal

## Why

The news desk sends its digest to Slack, daily and on request, but its story in pictures does not say so. The rules a reader stumbles over are only in the reference part: a day can come late, and a lost message is not sent again (#351, spec #341). Some sentences and drawings still show an agent that answers HTTP requests only.

## What Changes

- A new chapter of the story: a day ends, becomes ready and is sent once; why it can come late; why a lost message is not sent again; and somebody types `/digest`.
- Four drawings from the generator. The drawings that show the news desk without Slack are corrected: its map, and the root README's picture of the whole platform and of the agents' shapes.
- The table of classes and the list of words cover the new parts.
- The root README, the threat model and the architecture pages say that the news desk is in Slack.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-messages`: the README explains how a digest reaches Slack.

## Impact

`agents/newsdesk/README.md`, `README.md`, `docs/architecture`, `docs/figures` and the drawings. No code of an agent changes.
