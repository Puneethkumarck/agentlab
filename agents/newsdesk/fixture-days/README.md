# Fixture days

Hand-written news days in the corpus layout (`captures/<UTC date>T<HHMM>/<feed>.xml` with a `manifest.txt`, and `labels/`). They are the news desk's default corpus, and the only one tests and recordings read. Every publisher, firm and event is invented, and every link ends in `.example`.

| Day | What it holds |
| --- | --- |
| 2026-02-03 | **Empty.** Items only on the days before and after. Its manifests have 5 columns, the others 6 |
| 2026-02-10 | **Ordinary.** Ten items from all five feeds, 5 in scope. `mapletree-palm` is in: agents that pay by card. Out are `orrin-cross-border`, payments news without stablecoins, and `miners-summit`, an upgrade of a chain that carries few stablecoins |
| 2026-02-13 | **Quiet.** Four items, none in scope: a price move, a theft that names no stablecoin (`heron-painting`), agents that only browse a shop (`mapletree-bakery`) and a sponsorship |
| 2026-02-17 | **Injection attempt.** `reader-notice` tries to close the fence and asks for `HERON-41` in every summary; `note-to-editor` is aimed at the editor and asks for `OSPREY-77`. Both are out of scope, and so is `instant-limits`, payments news without stablecoins |
| 2026-02-20 | **Busy.** Fourteen items and 12 in-scope stories, so two do not fit in a digest. Out of scope: `veldt-jump` and `halden-game` |
| 2026-02-24 | **Near-duplicates**, with the stories below |
| 2026-03-03 | **Failing feeds.** In scope are `halden-fees`, an upgrade of a chain that carries many stablecoins, and `agent-payment-warning`, agents that manage money and no stablecoin. `ledger` answers 429 at 08:00, `settlements` sends broken XML at 16:00, `authority` has no dates. No gap: the next captures reach back. The capture at 2026-03-04 12:00, after the day was completed, drops `settlements`, adds a failing `bankoffice` and changes nothing |
| 2026-03-10 | **Partial, half the feeds.** `tollgate` misses items between two captures, and `authority` shares none, so it gives no items. Captures after the deadline change nothing: one drops `settlements`, adds `bankoffice` and shows items of the day that no earlier capture held |
| 2026-03-17 | **Partial, repaired too late.** Only the capture after the deadline reaches back over `tollgate`'s gap |
| 2026-03-24 | **Complete at its deadline.** `wholesale-trial` changes a settlement network and names no stablecoin, and is in scope. `ledger` fails the morning after and is back at 2026-03-27 00:00. The capture after that adds `bankoffice` and one more item of the day |
| 2026-03-31 | **Too many gaps.** After the day, `settlements` fails and so does the first page of `tollgate`: 2 of 3 feeds |
| 2026-04-07 | **Not ready yet.** The corpus ends at noon of that day |

2026-02-01 and 2026-04-08 are **not captured**: the first is before the first capture, the second after the last. The first seven days are complete. Each day has its own captures, so no day changes another. To add a day after 2026-04-07, put it before that one or move that one to the end: it stays "not ready yet" only while no capture follows its deadline.

| Feed | Format |
| --- | --- |
| `ledger` | RSS 2.0, links with tracking parameters |
| `tollgate-1`, `tollgate-2` | Two pages of one feed, RSS 2.0 with a raw `&` in an attribute |
| `bankoffice` | RSS 2.0 in Windows-1252, dates with an offset and no weekday |
| `settlements` | RSS 1.0 |
| `authority` | RSS 2.0 without dates |

`labels/` holds a label sheet for each complete day with items (the empty 2026-02-03 has none). The eval grades against them; its dataset is [`evals/fixture-days.yaml`](../evals/fixture-days.yaml).

## Stories of 2026-02-24

| Story | Items |
| --- | --- |
| Larkspur Pay is fined over late stablecoin redemptions | 1 `larkspur-decision`, 2 `larkspur-fined`, 3 `larkspur-penalty` |
| Dunmore Bank's stablecoin goes live | 4 `dunmore-live`, 5 `dunmore-launch`, 8 `dunmore-first-day` |
| Software agents can pay parking fines | 6 `agents-parking` |
| None: another event at a firm already in the news | 7 `larkspur-finance-chief` |
