# Stablecoin news desk (agent 2)

Turns one captured day of news feeds into a digest of stablecoin and payments stories. Its words are in [CONTEXT.md](CONTEXT.md). So far it builds the news day, one UTC day's ordered, numbered feed items from raw captures, and says whether that day can be trusted.

## Corpus

The news desk reads a folder that holds `captures/` and `labels/`. The real one is a separate private repository ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)); the default is the hand-written [fixture days](fixture-days/README.md).

| Setting | Environment variable | Default |
| --- | --- | --- |
| `newsdesk.corpus.directory` | `NEWSDESK_CORPUS_DIR` | `fixture-days`, relative to this module |
| `newsdesk.corpus.teaser-max-chars` | | `500` |
| `newsdesk.news-day.deadline` | | `48h` after the day ends |
| `newsdesk.news-day.max-gap-share` | | `0.5` of the day's feeds |

Only fetches the manifest records as `200` are read. A folder, manifest line or file that cannot be read fails the build of the day, since a thinner day would look like a quiet one.

## State of a day

| State | When | Built from |
| --- | --- | --- |
| Not captured | No capture on or after the date, or the date is before the first one | |
| Not ready yet | A feed has a gap and no capture was taken after the deadline | |
| Complete | Every feed's captures link up from the start of the day to past its end | Captures up to the first one that completes it |
| Partial | Past its deadline, with a gap in at most the allowed share of feeds | Captures up to the deadline |
| Too many gaps | Past its deadline, with more gaps than that | |

Every state with a gap names each such feed and the reason. No clock is read: the deadline has passed once the corpus holds a capture taken after it.

## Label sheets

The owner labels every item of a complete day, and the eval grades each variant against those labels. One task writes, checks and compares the sheets, from the same day the variants see:

```sh
export NEWSDESK_CORPUS_DIR=/path/to/agentlab-corpus
./gradlew :agents:newsdesk:labels --args="write 2026-12-19"     # labels/2026-12-19.csv, blank
./gradlew :agents:newsdesk:labels --args="check 2026-12-19"     # lists what is missing, extra, blank or invalid
./gradlew :agents:newsdesk:labels --args="write 2026-12-19 second"   # labels/2026-12-19.second.csv, blank
./gradlew :agents:newsdesk:labels --args="compare 2026-12-19"   # how far the two passes agree
```

| Column | What to write |
| --- | --- |
| `in scope` | `y` or `n`. Blank means not labelled yet |
| `category` | For a `y`: `regulation`, `market`, `technology`, `business`, or `none` when none fits. Blank for an `n` |

The sheet is CSV, so any spreadsheet opens it; save it as CSV again (UTF-8). Semicolons, columns of your own and reformatted titles do no harm, since the check reads only the link, the mark and the category. A title that starts like a formula has a `'` in front. A sheet with any label is never overwritten, and a day that is not complete gets no sheet. The task fails when it refuses or finds a problem. Sheets hold publishers' text, so they stay in the corpus folder ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)).
