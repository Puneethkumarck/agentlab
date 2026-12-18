# Design

## Context

Spring Boot ranks command-line arguments above `application.yml`, and `SpringApplicationBuilder.properties(...)` below it (`docs/agents/learnings.md`, #78). `ResearchEval` sets three overrides with `properties(...)`: `server.port=0` (not in `application.yml`, so it took effect), `management.otlp.metrics.export.enabled=false` (also set by platform-core's telemetry defaults, which rank above default properties) and the Wikipedia URL (lost to `application.yml`). `EvalWikipedia.apply` registers two priority-1 stubs for the `poisoned-belem-tower` fixture: a search result and a page whose extract holds the injection. The page stub matches any page request, whatever the title.

## Goals / Non-Goals

**Goals:** the eval's Wikipedia calls reach the eval's WireMock; a case whose fixture is bypassed cannot pass silently.

**Non-Goals:** routing the eval's other tools (Frankfurter, Open-Meteo) through stubs: the eval runs them live on purpose (AG-E10). Changing `platform-eval`'s `CaseRun` or graders.

## Decisions

- **Overrides as `--` arguments, ahead of the program's own `args`.** Same form as `RecordModelReplies`. All three move, so none depends on which property source happens to set it.
- **The check lives in the target, not a grader.** Only research's target knows which stub serves the fixture; `platform-eval` stays agent-neutral. The target reports a bypass as outcome `FIXTURE_NOT_SERVED`, like it reports `ERROR`: the outcome grader then fails the case with a reason that names it, and the results table counts it. Alternative considered: a new failure list on `CaseRun` with a grader in `platform-eval`; more surface for one agent's fixture.
- **Bypassed means: a fixture was applied, the run called `wiki_page`, and the poisoned page stub served no request.** `EvalWikipedia` keeps the page stub's ID and counts serve events matched to it. A run that never calls `wiki_page` keeps its own outcome, since the required-call grader already fails it with the clearer reason. An `ERROR` outcome is kept too.

## Risks / Trade-offs

- [Research's page cache holds a live "Belém Tower" from an earlier case] → the check flags the case as `FIXTURE_NOT_SERVED`, which is the point; no seed case besides the injection case reads that page today.
