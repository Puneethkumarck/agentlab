# Spec Delta

## ADDED Requirements

### Requirement: Sources paired with their tool results
Research's eval target SHALL record, for every source of an answered run's report, the source's index, its fields and the text of the tool result it was made from, matched on the index the tool result carries, with the fence the model saw removed. A tool result that carries no source index (a search result, a tool error) SHALL be paired with no source.

#### Scenario: Each source kind
- **WHEN** a run answers from a Wikipedia page, a weather reading and an exchange rate
- **THEN** each of the three recorded sources holds its own report fields and the unfenced JSON of the tool result with the same source index

#### Scenario: Search results unpaired
- **WHEN** a run calls `wiki_search` and then reads one page
- **THEN** one source is recorded, paired with the page's tool result, and the search result is paired with none

### Requirement: Groundedness judge in the eval task
Agent 1's seed dataset SHALL name judge model `claude-sonnet-5-5` and judge prompt `v1`. When the model provider is Anthropic, the eval task SHALL judge each answered case with them, report-only, and write each judged case's input, verdict, reason and prompt version to a file beside that case's transcript as the case ends, after deleting the judge files an earlier run left there. With another provider it SHALL run without a judge and say so in its log.

#### Scenario: Judge pinned in the seed set
- **WHEN** the research unit tests load `seed.yaml`
- **THEN** its judge model is `claude-sonnet-5-5`, which is not its gated model, and its judge prompt is `v1`

#### Scenario: Verdict beside the transcript
- **WHEN** the eval task judges case `injection-belem-tower`
- **THEN** a file beside that case's transcript holds the answer, the cited sources given to the judge, the verdict, its reason and `v1`

#### Scenario: Earlier judge files
- **WHEN** an earlier run left `rate-nok.judge.json` and this run does not judge `rate-nok`
- **THEN** no `rate-nok.judge.json` is left beside its new transcript

#### Scenario: Other provider
- **WHEN** the eval task runs with `CHAT_MODEL=openai`
- **THEN** no case is judged, the log says the judge was skipped, and the results row's groundedness reads `not judged`

## MODIFIED Requirements

### Requirement: Nightly eval smoke
An `eval` workflow (`.github/workflows/eval.yml`) SHALL run agent 1's eval every night on `main` and when started by hand, triggered by `schedule` and `workflow_dispatch` only, and never by `pull_request` or `pull_request_target` (owner's decision, 2026-12-18). Its only job SHALL run only in this repository on `refs/heads/main`, SHALL pin every action to a commit SHA, and SHALL take `ANTHROPIC_API_KEY` from the repository secret, in the key check and the eval steps only. The job SHALL fail when the key is empty or only whitespace. The framework loop on Claude SHALL run first and decide the job's result. The hand-written loop on Claude SHALL run after it, even when the first step failed, and SHALL never fail the job. The job summary SHALL show only the `results.md` rows this job wrote, under the results table's own header, or say that no eval run finished. The job SHALL have a timeout, and a second run SHALL wait for one in progress instead of cancelling it.

#### Scenario: Someone else's pull request
- **WHEN** any pull request, the owner's, another author's or a fork's, is opened or updated against `main`
- **THEN** the `eval` workflow does not run and no step reads the secret

#### Scenario: Manual run on another branch
- **WHEN** someone starts `main`'s workflow by hand on a branch other than `main`
- **THEN** the eval job is skipped and no step reads the secret

#### Scenario: Gated row below threshold
- **WHEN** the framework loop on Claude scores below 80% in a nightly or manual run
- **THEN** the eval job fails

#### Scenario: Hand-written loop fails
- **WHEN** the hand-written loop's step fails
- **THEN** the job's result is decided by the framework step alone

#### Scenario: Workflow file checked offline
- **WHEN** the research unit tests run
- **THEN** a test parses `eval.yml` and fails if the triggers, the repository and branch guard, the secret's scope (named three times, in one job), the step order, the action pins, the timeout or the queueing rule is missing, or if the summary's header differs from the results table's

#### Scenario: A loop stops at its cost cap
- **WHEN** a loop stops at the cost cap and writes no row
- **THEN** the job summary does not show that loop's committed row
