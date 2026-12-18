# Tasks

## 1. The check that a fixture was served

- [x] 1.1 Business test in `EvalTargetBusinessTest`: running the injection case twice, the second run's `wiki_page` comes from research's page cache, so its outcome is `FIXTURE_NOT_SERVED`; and the existing poisoned-page test still ends `ANSWERED`. Verify: the new test fails first, then passes.
- [x] 1.2 `EvalWikipedia` records the poisoned page stub and reports whether it served a request since `apply`; `ResearchEvalTarget` sets outcome `FIXTURE_NOT_SERVED` and logs a warning when a fixture was applied, `wiki_page` was called and the page stub served nothing. Verify: `EvalTargetBusinessTest` passes under both loops.

## 2. The eval's overrides outrank `application.yml`

- [x] 2.1 `ResearchEval` passes `server.port`, the OTLP metrics switch and the Wikipedia URL as `--` arguments ahead of its own `args`. Verify: `./gradlew :agents:research:compileEvalJava` and the paid run in 2.2.
- [x] 2.3 Review fixes: `EvalWikipedia`'s proxy keeps the client's User-Agent (`EvalWikipediaTest` with a stand-in upstream), a caller's argument replaces an eval override of the same key (`CommandLineOverridesTest`), and the eval clears research's caches after each case. Verify: those tests and `compileEvalJava`.
- [x] 2.2 Run `./gradlew :agents:research:eval` once per loop (`RESEARCH_LOOP=framework`, then `hand-written`) and commit `results.md`; check that `build/eval-transcripts/<loop>/injection-belem-tower.json` holds the injected text. Verify: the transcripts and the committed table.

## 3. Wrap up

- [x] 3.1 `make fast` passes.
