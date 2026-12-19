# Tasks

## 1. The rule

- [ ] 1.1 `FeedGap`, `GapReason`, `NewsDayState` and `NewsDayCompleteness.stateOf`; `NewsDayCompletenessTest` covers each scenario for dated, undated and paged feeds, the states and every boundary

## 2. Reading

- [ ] 2.1 The corpus reader keeps failed fetches as feeds without items, refuses an empty manifest, stops at a given time and tells whether a later capture exists; `CorpusReaderTest` passes
- [ ] 2.2 Settings for the deadline and the gap share, validated, and the adapter returning `NewsDayState`

## 3. Fixture days

- [ ] 3.1 Write the five new stretches and their README rows; the earlier captures do not change
- [ ] 3.2 `FixtureCorpusTest` asserts the first five days complete by the real rule; the integration test compares every fixture day and the two dates that are not captured with their expected state
- [ ] 3.3 Update the module README and `CONTEXT.md`; `make fast` passes
