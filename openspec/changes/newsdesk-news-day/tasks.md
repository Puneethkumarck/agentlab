# Tasks

## 1. Module

- [ ] 1.1 Add `agents:newsdesk` to the build with jsoup in the catalog, `ArchitectureTest`, `ModuleTestShapeTest` and its ArchUnit store, and no production code; both tests pass and the commit is pushed before 1.2
- [ ] 1.2 Add the application, its settings (corpus directory, teaser length) and an integration test that the context starts with the defaults

## 2. Domain

- [ ] 2.1 `ItemLink` removes tracking parameters and rejects links that are not absolute http(s); `ItemLinkTest` passes
- [ ] 2.2 `NewsDay.from` assigns days, handles undated items, deduplicates, orders and numbers; `NewsDayTest` covers each scenario

## 3. Reading the corpus

- [ ] 3.1 Manifest lines of 5 and 6 columns, page names and malformed lines; `ManifestEntryTest` passes
- [ ] 3.2 The lenient feed parser: RSS 2.0 and 1.0, malformed markup, Windows-1252, dates, teasers; `FeedParserTest` passes
- [ ] 3.3 The corpus reader: capture folders in order, `200` only, errors naming the path; `CorpusReaderTest` passes

## 4. Fixture days

- [ ] 4.1 Write the five fixture days as the design's table lays them out, with a README that names each day's purpose, the near-duplicate stories and the injection markers; a unit test checks that each dated feed's captures surround and reach past its day
- [ ] 4.2 The adapter behind `NewsDayProvider`, with an integration test that compares each fixture day with its expected news day
- [ ] 4.3 Add a module README (corpus layout, settings) and the paged-feed sentence in `CONTEXT.md`; `make fast` passes
