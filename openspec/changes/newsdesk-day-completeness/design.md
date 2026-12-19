# Design

## Context

See proposal.md for why. #87 left `NewsDay.from(date, captures)` as a pure function, so a day is frozen by passing it fewer captures. Its corpus reader drops failed fetches and gives each page of a feed as its own entry under the feed's name, in manifest order.

## Goals / Non-Goals

**Goals:** one pure domain rule with no clock, tested without files; a frozen day that a later capture cannot change, not even a corrupt one after the deadline.

**Non-Goals:** error codes and HTTP (#93).

## Decisions

**A domain record holds the rule.** `NewsDayCompleteness(deadline, maxGapShare)` has `stateOf(date, captures, deadlinePassed)` and returns the sealed `NewsDayState`: `NotCaptured`, `NotReady`, `Complete`, `Partial` or `TooManyGaps`. It is a policy with its own settings, not a pass-through service (AG-H6). Configuration makes the bean from validated properties.

**The freezing capture is found by walking forward.** Each capture from the day's end to the deadline is tried in time order, with the feeds named up to it, and the first one where every feed passes freezes the day. Judging all captures up to the deadline at once would let a feed added after the freeze break a complete day.

**One walk for both kinds of feed.** A feed's usable captures are visited in time order, carrying one flag, "nothing missed since the day began".

| Feed | The flag turns on when | It stays on when |
| --- | --- | --- |
| Dated | the oldest item is at or before 00:00 UTC | the oldest item is at or before the previous usable capture's time |
| Undated | the capture was taken before the day | it shares a link with the previous usable capture |

The feed passes at a capture taken at or after the day's end with the flag on. A dated feed can therefore recover when a later capture reaches all the way back. An undated one cannot. The walk uses the feed's whole history, since a failed fetch right before the day leaves no gap when an earlier one links up.

**Dated or undated** is decided from the feed's captures up to the one being tried: one dated item makes it dated.

**A fetch that yields no items is no capture of that feed**, whether it failed or returned a body with nothing to read. The reader keeps a failed fetch as a feed entry with no items, which says everything the rule needs: the feed was asked for and gave nothing. A dated feed's capture in which no item has a readable date is treated the same way, since it cannot say how far back it reaches.

**Pages count up to the first empty one.** When page 2 fails, page 3 cannot vouch for what page 2 held, and when page 1 fails, nothing vouches for the newest items. So a feed's reach in one capture comes from its pages up to the first one without items. The items of later pages still belong to the day.

**Times are the folder's minute.** It is at or before every fetch of that capture, so "taken at or after 24:00" and "reaches back to the previous capture" are never claimed too early. A capture taken at exactly 00:00 is after the day that ends there, and not before the day that starts there.

**Reasons.** `GapReason`: `NO_ITEMS_CAPTURED`, `START_NOT_REACHED`, `NOT_CAPTURED_AFTER_DAY`, `MISSED_BETWEEN_CAPTURES`; the first that holds is given.

**The rule applies the deadline; reading stops there too.** `stateOf` ignores captures after the deadline itself. The reader parses captures up to the deadline, and looks only at the folder names of later ones to know that it has passed. A corrupt capture after the deadline then cannot break a frozen day, and an old day costs no more as the corpus grows. A corrupt capture between a complete day's freeze and its deadline still fails loudly; it is at most 48 hours of captures, and the owner must fix it anyway.

**A manifest that names no feed is corrupt.** Otherwise a day with no feeds would pass, since every one of its none passes.

**The share is a `BigDecimal`,** so a setting such as 0.3 of 10 feeds allows exactly 3.

### Fixture days

New stretches after 2026-03-04, so the first five days' items do not change. Deadline = 00:00 UTC three days after the date.

| Day | State | Captures | Feeds |
| --- | --- | --- | --- |
| 2026-03-10 | partial, 2 of 4 | 03-09T1800, 03-10T1200, 03-11T0600, 03-13T0600 | `ledger`, `settlements` pass; `tollgate` (both pages) misses items between the first two; `authority` shares nothing between the second and third. The late capture drops `settlements`, adds `bankoffice` and holds items of the day that no earlier one did |
| 2026-03-17 | partial, 1 of 2 | 03-16T1800, 03-17T1200, 03-18T0600, 03-20T0600 | `ledger` passes; `tollgate` misses items, and only the late capture reaches back |
| 2026-03-24 | complete at its deadline | 03-23T1800, 03-24T1200, 03-25T0600, 03-27T0000, 03-27T0600 | `settlements` passes; `ledger` fails at 03-25T0600 and is back at the deadline. The last capture adds `bankoffice` and one more `ledger` item of the day |
| 2026-03-31 | too many gaps, 2 of 3 | 03-30T1800, 03-31T1200, 04-01T0600, 04-03T0600 | `ledger` passes; `settlements` fails at 04-01T0600; `tollgate-1` fails there while `tollgate-2` does not |
| 2026-04-07 | not ready yet | 04-06T1800, 04-07T1200 | `ledger`, `authority`; the corpus ends here |

2026-02-01 and 2026-04-08 are not captured. The existing 2026-03-03 is the day with failed fetches and no gap. It gains a capture between its freeze and its deadline, 03-04T1200, that drops `settlements`, adds `bankoffice` (which fails) and holds one more item of the day: judging everything up to the deadline would change the day.

`FixtureCorpusTest` now asserts the first five days with the real rule, which replaces the approximation in `CaptureCoverage`.

## Risks / Trade-offs

- [A dated feed's one very old pinned item makes every capture "reach back"] → The spec's rule; no captured feed does this today.
- [An undated feed added to the schedule makes the next day partial] → Intended: nobody can tell the age of its items.
