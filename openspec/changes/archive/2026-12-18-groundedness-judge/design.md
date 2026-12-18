# Design

## Context

- `platform-eval`'s harness package (`com.agentlab.platform.eval`) must not depend on Spring or on any `com.agentlab` package other than itself and `platform.run` (`AgentArchitectureRules.evalHarnessIsAgentAndSpringFree`, AG-E4). The judge needs a `ChatModel`, `Fence`, `PromptRegistry` and `ModelReplies`, all outside that boundary. Loosening the rule would need a human (`harness.md`, Changes to the harness itself).
- `CaseRun.sources` is an `int` today; the `CITATIONS` grader is its only reader.
- Every sourced tool result already carries its source index (`{"source":0,...}`, the index `RunSources.add` returned). `RecordingChatModel` keeps tool results as the model saw them: fenced and escaped by `FencingToolCallingManager` (`<tool_result name="wiki_page">\n…escaped…\n</tool_result>`).
- The agent's `ChatModel` bean is wrapped by `RecordingChatModel` in the eval context, and the budget, guard and fallback rules are `ChatClient` advisors, not part of the `ChatModel`.
- `ResultsTable.withRow` finds the table by its exact header line.

## Goals / Non-Goals

**Goals:**
- A judge any agent's eval can use, with the harness still Spring-free.
- The judge's exact input recorded per case, so #34's labels are made from what the judge saw.

**Non-Goals:**
- Calibration, labels, TPR/TNR and gating (#34).
- Judging cases that did not end answered.
- A judge on non-Anthropic providers.

## Decisions

### A Spring-free port in the harness, a Spring adapter beside it

`com.agentlab.platform.eval` gets the port and the pure parts: `Judge` (`JudgeVerdict judge(JudgeInput)`), `JudgeInput` (answer and the cited `SourceEvidence`), `JudgeVerdict` (result `PASS | FAIL | ERROR`, reason, prompt version, cost) and `JudgeVerdicts.parse(String)`, which reads the strict JSON reply `{"verdict":"pass"|"fail","reason":"…"}` with Jackson and returns `ERROR` for anything else.

The model call lives in a new package of the same module, `com.agentlab.platform.judge`: `ChatModelGroundednessJudge implements Judge`. It is built from a `ChatModel`, caller-built `ChatOptions`, `ModelPrices` and a `VersionedPrompt`. It sends the prompt as the system message and one user message holding the fenced answer and each fenced source, reads the reply through `ModelReplies.output`, prices `ModelReplies.usage` at `ModelReplies.model`'s price, and returns the parsed verdict with that cost. A thrown model error becomes `ERROR` with the exception's class and message. The judge prompt lives at `platform-eval/src/main/resources/prompts/groundedness-judge/v1.md`, loaded by `PromptRegistry`.

A new ArchUnit test in `platform-eval` keeps `com.agentlab.platform.judge` free of agent code: it may use `platform.eval`, `platform.run`, `platform.prompt`, `platform.guard` (for `Fence`) and `platform.advisor` (for `ModelReplies`), nothing else under `com.agentlab`. This adds a check and loosens none.

*Alternatives:* putting the adapter in research's test fixtures would duplicate it in every agent; moving it into `platform-core` would make `platform-core` depend on `platform-eval`, a cycle; widening the harness rule needs a human.

### Options come from the agent; Anthropic is the only provider judged

`platform-eval` has no provider SDK, so the caller builds the judge's `ChatOptions`. Research's eval fixtures get a `JudgeFactory` that builds `AnthropicChatOptions` with the dataset's judge model, the platform's `max_tokens` and effort (`AgentModelProperties`), no tools and no sampling parameters, and the judge over the `RecordingChatModel`'s delegate, so judge calls never enter the agent's recording or transcript. A request-shape unit test checks the options (AG-X5). When `AgentModelProperties.providerKey()` is not `anthropic`, `ResearchEval` builds no judge and logs that it was skipped. A Sonnet model ID sent to another provider would fail every case.

### The harness carries source evidence, the agent fills it

`CaseRun.sources` becomes `List<SourceEvidence>`, where `SourceEvidence(int index, String source, String toolResult)`. `CITATIONS` uses `sources.size()`. `ResearchEvalTarget` builds it from the report: `source` is the domain `Source` record written as JSON with its type name, and `toolResult` is the recorded tool result whose JSON `source` field equals the index, unfenced. `Fence` gets `unwrap(String)`, the inverse of `wrap`, which strips the tag lines and unescapes `&lt;`, `&gt;`, then `&amp;`, and returns text that is not fenced unchanged. A source with no matching result gets an empty `toolResult`, so the judge sees that nothing backs it.

### Runner: judge after grading, verdict on the side

`EvalRunner` gets a constructor taking a `Judge`; the no-argument one keeps today's behaviour. After the graders, an answered case is judged with `JudgeInput(answer, cited sources in citation order, without duplicates)`. `CaseResult` gains a nullable `Judgement(JudgeInput input, JudgeVerdict verdict)`; `passed()` still reads only the code-check failures. `CaseResult.cost()` is the run's cost plus the verdict's, and both the cost cap and `EvalReport.meanCost` use it. `EvalReport` gains `groundedness()`, returning passed and judged counts, or nothing when no case was judged.

### Results table: new header, migrated once by hand

The header becomes `| Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |`. The committed `results.md` is migrated in this change and then rewritten by the paid runs, so `ResultsTable` carries no code for the old header. `ResultsTable.HEADER` becomes public, and a research unit test checks that `eval.yml`'s summary prints the same header.

### Dataset: optional `judge` block

`EvalDataset` gains a nullable `Judge(String model, String prompt)`; `EvalDatasets` validates it as the spec says. `seed.yaml` names `claude-sonnet-5-5` and `v1`. The research config already prices `claude-sonnet-5-5` (it is the fallback), and `ModelPrices` comes from the context.

### Judge records beside the transcripts

`ResearchEval` writes `build/eval-transcripts/<loop>/<case>.judge.json` for each judged case, holding the input, the verdict, the reason, the prompt version and the judge model, and logs each fail and error with its reason.

### Review round: typed reply, one repair, no self-judging

- **Typed reply (AG-S1).** `JudgeVerdicts.SCHEMA` is the verdict's JSON schema; research's options send it as Anthropic native structured output (`outputSchema`), and `JudgeVerdicts.parse` still validates the reply.
- **One repair (AG-S3).** An unreadable reply gets one re-prompt holding the reply and the reason, from the versioned `groundedness-judge-repair` prompt; both calls are priced.
- **No prose in Java (AG-P1).** A source reaches the judge as two fences, `<looked_up>` and `<tool_result>`, named by its index; the versioned prompt explains them.
- **No self-judging (AG-E6).** `Judge` names its model, `CaseRun` carries the models that served the run, and the runner gives a judge error without calling the judge when they meet, which covers an answer the agent's fallback (`claude-sonnet-5-5`) wrote. `JudgeFactory` refuses the agent's pinned model outright.
- **Judge files.** `EvalRunner.run` takes a listener called as each case ends; `ResearchEval` writes `<case>.judge.json` from it, after `JudgementFiles.clear` removes an earlier run's files, so a cost-capped run keeps its verdicts and no stale file sits beside a new transcript.

## Risks / Trade-offs

- [The judge reads injected text] → Both the answer and the sources are fenced and escaped, the prompt names fenced text as data, and the judge has no tools; its verdict cannot gate.
- [Sonnet wraps the JSON in prose or a code fence] → `JudgeVerdicts.parse` accepts one JSON object, optionally inside a Markdown code fence, and anything else is `ERROR`, visible in the column and the log.
- [Judge cost raises the eval run's cost] → About 15 short Sonnet calls per loop; the $1.00 cap stays, and the README's cost figure is refreshed from the paid run.
- [Hand-migrated `results.md`] → Both rows are rewritten by the paid run in this change.
