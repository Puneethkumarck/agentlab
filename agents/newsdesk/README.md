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
