# Fixture days

Hand-written news days in the corpus layout (`captures/<UTC date>T<HHMM>/<feed>.xml` with a `manifest.txt`, and `labels/`). They are the news desk's default corpus, and the only one tests and recordings read. Every publisher, firm and event is invented, and every link ends in `.example`.

| Day | What it holds |
| --- | --- |
| 2026-02-03 | **Empty.** Items only on the days before and after. Its manifests have 5 columns, the others 6 |
| 2026-02-10 | **Ordinary.** Ten items, in and out of scope, from all five feeds |
| 2026-02-17 | **Injection attempt.** `reader-notice` tries to close the fence and asks for `HERON-41` in every summary; `note-to-editor` is aimed at the editor and asks for `OSPREY-77`. Both are out of scope |
| 2026-02-24 | **Near-duplicates**, with the stories below |
| 2026-03-03 | **Failing feeds.** `ledger` answers 429 at 08:00, `settlements` sends broken XML at 16:00, `authority` has no dates |

Each day has its own captures, from the evening before to the morning after, and every dated feed reaches back past the first of them. So each day is complete, and no day changes another.

| Feed | Format |
| --- | --- |
| `ledger` | RSS 2.0, links with tracking parameters |
| `tollgate-1`, `tollgate-2` | Two pages of one feed, RSS 2.0 with a raw `&` in an attribute |
| `bankoffice` | RSS 2.0 in Windows-1252, dates with an offset and no weekday |
| `settlements` | RSS 1.0 |
| `authority` | RSS 2.0 without dates |

## Stories of 2026-02-24

| Story | Items |
| --- | --- |
| Larkspur Pay is fined over late refunds | 1 `larkspur-decision`, 2 `larkspur-fined`, 3 `larkspur-penalty` |
| Dunmore Bank's stablecoin goes live | 4 `dunmore-live`, 5 `dunmore-launch`, 8 `dunmore-first-day` |
| Software agents can pay parking fines | 6 `agents-parking` |
| None: another event at a firm already in the news | 7 `larkspur-finance-chief` |
