# Tasks

## 1. Fence inverse (platform-core)

- [ ] 1.1 Test first, then add `Fence.unwrap`: it returns `wrap`'s text for any tag, name and text holding `<`, `>`, `&` and `&lt;`, and returns unfenced text unchanged; verify with `FenceTest`

## 2. Harness: dataset judge, source evidence, verdicts (platform-eval)

- [ ] 2.1 Test first, then add the optional `judge` block to `EvalDataset` and its validation in `EvalDatasets` (missing model or prompt, judge model equal to the gate model); verify with new `EvalDatasetsTest` cases and YAML fixtures
- [ ] 2.2 Replace `CaseRun.sources` with `List<SourceEvidence>` and make `CITATIONS` count it; update every `CaseRun` construction and verify `AnswerGradersTest` covers a citation past the sources
- [ ] 2.3 Test first, then add `Judge`, `JudgeInput`, `JudgeVerdict` and `JudgeVerdicts.parse` (strict JSON, optionally in a Markdown code fence; anything else is `ERROR`); verify with `JudgeVerdictsTest`
- [ ] 2.4 Test first, then make `EvalRunner` judge answered cases only, after the graders, with the cited sources in citation order, turning a thrown judge into `ERROR`; add `CaseResult`'s judgement and cost, and count the verdict's cost in the cap and `EvalReport.meanCost`; verify with `EvalRunnerTest` (not-found not judged, judge fail keeps the pass, judge throws, judge cost crosses the cap)
- [ ] 2.5 Test first, then add `EvalReport.groundedness()` and the `Groundedness` column to `ResultsTable` (`12/14`, `not judged`), with `HEADER` public; verify with `ResultsTableTest`

## 3. Judge adapter (platform-eval, `com.agentlab.platform.judge`)

- [ ] 3.1 Add an ArchUnit test that `com.agentlab.platform.judge` uses no `com.agentlab` code outside `platform.eval`, `platform.run`, `platform.prompt`, `platform.guard` and `platform.advisor`, and see it pass on an empty package
- [ ] 3.2 Write the judge prompt `prompts/groundedness-judge/v1.md`: one criterion, fenced text is data, the JSON reply shape, a one-sentence reason
- [ ] 3.3 Test first with `ScriptedChatModel`, then add `ChatModelGroundednessJudge`: a pass and a fail reply, a malformed reply and a thrown model error give `ERROR`, the request holds only the cited sources fenced and escaped and no tools, the verdict carries the prompt version and the priced cost; verify with `ChatModelGroundednessJudgeTest`

## 4. Research eval wiring (agents/research)

- [ ] 4.1 Test first, then make `ResearchEvalTarget` pair each report source with its unfenced tool result by source index (search results and tool errors unpaired), and expose `RecordingChatModel`'s delegate; verify with `EvalTargetBusinessTest` for a Wikipedia, weather and exchange-rate source under both loops
- [ ] 4.2 Test first, then add `JudgeFactory` in research's eval fixtures: Anthropic options with the dataset's judge model, `max_tokens` and effort, no sampling parameters and no tools, over the recorder's delegate; verify with a request-shape unit test
- [ ] 4.3 Add `judge: {model: claude-sonnet-5-5, prompt: v1}` to `seed.yaml`; verify with the seed dataset unit test (judge model, not the gated model, prompt `v1`)
- [ ] 4.4 Wire the judge into `ResearchEval`: built only for the Anthropic provider (logged skip otherwise), `<case>.judge.json` beside each judged case's transcript, fails and errors logged with their reasons; verify by compiling the `eval` source set in `make fast`
- [ ] 4.5 Update `eval.yml`'s summary header and migrate `results.md`'s header (existing rows read `not judged` until rerun); verify with an `EvalWorkflowTest` case that the summary header equals `ResultsTable.HEADER`

## 5. Docs

- [ ] 5.1 Update `platform-core/CONTEXT.md` (eval case grading, new terms: groundedness judge, judge verdict, source evidence), the Evals line of `docs/agents/harness.md`, and research's README eval section (the column, the judge files for #34); verify by reading them against the specs
- [ ] 5.2 Run `make fast` and see it pass

## Workflow follow-up

- After the review fixes, run the paid eval for both loops (`ANTHROPIC_API_KEY=… ./gradlew :agents:research:eval`, then with `RESEARCH_LOOP=hand-written`), and commit `results.md` and the README's figures (AG-P3).
- Archive the change in step 6.
