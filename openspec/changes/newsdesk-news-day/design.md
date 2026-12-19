# Design

## Context

See proposal.md for why. The corpus repository defines the layout. Its 60 captured files were parsed once with the approach below (structure only, nothing copied): every `<item>` was found, every date read, and only `utm_*` query parameters occurred. Several fail a strict XML parse (a raw `&` in an attribute), one feed is Windows-1252, one is RSS 1.0 and one has no dates.

## Goals / Non-Goals

**Goals:** the day is a pure function of a list of captures, so #88 can pass only the captures up to the freezing one.

**Non-Goals:** completeness; HTTP, model or `platform-core` wiring (the module needs none of it before #93).

## Decisions

**Layers.** The domain (`domain.newsday`) holds `NewsDay.from(date, captures)` with every rule about day, duplicates, order and numbers, plus `ItemLink` (normalisation) and the port `NewsDayProvider`. Infrastructure (`infrastructure.corpus`) holds the adapter, the corpus reader, the manifest and the feed parser. There is no domain service: it would only pass the call on (AG-H6). There is no MapStruct mapper: the parser reads markup, not a DTO.

**jsoup, not a strict parser with repairs.** Its XML mode never fails on malformed markup, reads the encoding from the XML declaration, and its HTML mode turns a description into text. ROME and the JDK parsers stop at the first raw `&`; a regex clean-up before them would have to grow with each new defect.

**Titles are text, descriptions are HTML.** RSS descriptions carry HTML, so a description's decoded text is parsed as HTML. A title's decoded text is not, or a title that mentions a tag would lose words; only its character references are decoded a second time, for feeds that escape twice.

**A field belongs to the nearest item.** An unclosed sibling nests the fields after it, so a field may be any descendant of its item, but never one inside a nested item or a description.

**One capture, one time: the folder name.** Manifest lines of one capture differ by seconds, which would make page 2 of a feed look newer than page 1 in the feed's first capture. The folder's minute is at or before every fetch in it, so it never claims a feed was read later than it was.

**Pages by name.** `<feed>-<number>` is a page of `<feed>`. No other real feed name ends in a number, and the rule needs no list to keep up to date.

**Undated items follow their first sighting.** An undated copy counts only when it is the first copy of that link in that feed, dated or not, so it can never land on a later day.

**Links: remove `utm_*` only.** The normalised link is the owner's label key (#94), so the rule stays narrow and fixed in code, not in settings.

**Teaser length 500.** Nine of ten captured descriptions are shorter. It counts code points, so no surrogate pair is split.

**Corpus directory is a file path**, `fixture-days` by default, relative to the working directory, which Gradle sets to the module. `NEWSDESK_CORPUS_DIR` overrides it. Classpath resources were rejected: folders inside a jar cannot be listed as files, and the real corpus is a checkout. #93's container copies or mounts the folder. The test tasks declare it as an input and drop the variable, so no test reads the private corpus.

**Corrupt corpus fails loudly.** An unreadable folder, manifest line or missing `200` file throws `CorpusUnreadableException`; a thinner day would look like a quiet one.

### Fixture days

One timeline, five separate stretches, so no stretch changes another. Feeds are invented, with `.example` links: `ledger` (RSS 2.0), `tollgate-1` and `tollgate-2` (pages, raw `&`), `bankoffice` (Windows-1252, dates with `-0500` and no weekday), `settlements` (RSS 1.0) and `authority` (no dates). Each cell is the oldest item the feed holds in that capture. Every item of a day is in a capture up to the one that completes it.

| Day | Captures | Feeds |
| --- | --- | --- |
| Empty, 2026-02-03 | 02-02T1800, 02-03T1200, 02-04T0600 | `ledger`, `settlements`: oldest item 02-02 or earlier in all three; none on 02-03 |
| Ordinary, 2026-02-10 | 02-09T1800, 02-10T1200, 02-11T0600 | all; dated feeds' oldest item is before 02-09T18:00 in all three; `authority`'s first capture ever is 02-09T1800, and consecutive captures share items |
| Injection, 2026-02-17 | 02-16T1800, 02-17T1200, 02-18T0600 | `ledger`, `settlements`: oldest item before 02-16T18:00 |
| Near-duplicates, 2026-02-24 | 02-23T1800, 02-24T1200, 02-25T0600 | `ledger`, `tollgate-1`, `tollgate-2`, `settlements`: oldest item before 02-23T18:00 |
| Failing feeds, 2026-03-03 | 03-02T1800, 03-03T0800, 03-03T1600, 03-04T0600 | `ledger` (429 at 0800), `settlements` (broken XML at 1600), `authority`: the good captures reach back before 03-02T18:00, and `authority`'s share items |

A test asserts the last scenario of the spec for dated feeds. #88 asserts completeness with the real rule.

## Risks / Trade-offs

- [Every build parses the whole corpus: about 0.3 s per captured day] → Fine for fixture days and the first weeks; #88 bounds the captures after the day, and undated feeds need the earlier ones.
- [A publisher that moves an item's publish time to the next day puts it on both] → Accepted by the rule that a link may appear on another day.
- [Decoded text can hold a literal closing tag] → Titles and teasers are untrusted; #93 fences them when it builds the prompt.
