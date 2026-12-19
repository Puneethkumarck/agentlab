# Stablecoin news desk (agent 2)

Turns one captured day of news feeds into a digest of stablecoin and payments stories. Its words are in [CONTEXT.md](CONTEXT.md). So far it builds the news day: one UTC day's ordered, numbered feed items, from raw captures.

## Corpus

The news desk reads a folder that holds `captures/` and `labels/`. The real one is a separate private repository ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)); the default is the hand-written [fixture days](fixture-days/README.md).

| Setting | Environment variable | Default |
| --- | --- | --- |
| `newsdesk.corpus.directory` | `NEWSDESK_CORPUS_DIR` | `fixture-days`, relative to this module |
| `newsdesk.corpus.teaser-max-chars` | | `500` |

Only fetches the manifest records as `200` are read. A folder, manifest line or file that cannot be read fails the build of the day, since a thinner day would look like a quiet one.
