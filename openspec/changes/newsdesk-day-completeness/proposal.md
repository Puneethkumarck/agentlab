# Proposal

## Why

A feed shows only its newest items, so a feed that is not captured often enough loses items for good, and the day then looks quieter than it was. The news desk must know which days it can trust before any model call, and a day must never change after it was read once (issue #88, spec #86).

## What Changes

- For any date the news desk says whether the day is not captured, not ready yet, complete, partial, or has too many gaps. Every state that is not complete and has captures names each feed with a gap and why.
- A complete or partial day is frozen: it is built only from the captures up to the one that completed it, or up to its deadline. Later captures change nothing.
- The deadline (48 hours) and the share of feeds that may have a gap (half) are settings.
- A capture now remembers the feeds whose fetch failed, so a feed that fails every time is not mistaken for one that was never asked for.
- Five new fixture stretches cover a partial day with exactly half its feeds missing, a day only a late capture would complete, a day completed at its deadline, a day with too many gaps and a day not ready yet.

Out of scope: HTTP errors and their codes, and naming the gaps in an answer (#93); label sheets (#94).

## Capabilities

### New Capabilities
- `newsdesk-day-completeness`: when a news day is complete, partial, not ready, refused or not captured, and which captures it is frozen from.

### Modified Capabilities

## Impact

- `agents/newsdesk` only: `NewsDayProvider` returns the day's state instead of a bare news day. Nothing calls it yet.
- New settings `newsdesk.news-day.deadline` and `newsdesk.news-day.max-gap-share`.
- `agents/newsdesk/CONTEXT.md` gains the words gap, not captured, not ready yet and too many gaps.
