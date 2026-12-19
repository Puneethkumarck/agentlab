# Proposal

## Why

Every news desk variant must read the same input, so a UTC day's feed items have to come out of the raw captures the same way every time: same items, same order, same numbers (issue #87, spec #86). Nothing reads the captures yet, and agent 2 has no module.

## What Changes

- A new module, `agents/newsdesk`, with its ArchUnit and test-shape tests before any production code.
- It builds one UTC day's ordered, numbered list of feed items from a folder of raw captures: manifests decide what is read, a lenient parser reads RSS 2.0 and 1.0, and items are deduplicated by normalised link.
- The corpus folder and the teaser length are settings. The folder defaults to hand-written fixture days kept with the code.
- Five fixture days: empty, ordinary, injection attempt, near-duplicates with known stories, and failing feeds. None holds publishers' text.

Out of scope: whether a day is complete, partial or not captured (#88), any HTTP endpoint or model call (#93), and label sheets (#94).

## Capabilities

### New Capabilities
- `newsdesk-news-day`: how a UTC day's feed items are built from the raw captures.

### Modified Capabilities

## Impact

- New module `agents/newsdesk` in `settings.gradle`; new dependency jsoup in the version catalog.
- `agents/newsdesk/CONTEXT.md`: a publisher's pages count as one feed, as spec #86 already says.
- No change to agent 1 or the platform modules.
