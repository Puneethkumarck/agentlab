# Stablecoin news desk (agent 2)

Turns one captured day of news feeds into a digest of stablecoin and payments stories. Its words are in [CONTEXT.md](CONTEXT.md), its error codes in [ERRORS.md](ERRORS.md) and its threat model in [THREAT-MODEL.md](THREAT-MODEL.md). So far it has one of its six variants, the **baseline**, which builds the digest in one model call.

## The story in pictures

Five publishers report the same event, and you read it five times. Somewhere between them is the one item that matters to you. The news desk reads the whole day for you, and tells each story **once, with links to everyone who reported it**.

![Eight items from three feeds go into one call to Claude and come out as four stories with their sources.](docs/images/big-idea.svg)

In the drawings, green is the agent, amber is plain code, purple is the outside world, yellow is data and the digest, and red is something that went wrong. All the news shown here is invented: it comes from the [fixture days](fixture-days/README.md).

### Code leads, Claude writes

The [research assistant](../research/README.md#the-story-in-pictures) lets Claude choose the next step, because nobody knows beforehand what a question needs. A digest is different: the steps are always the same. So here code decides the order, and Claude does the one part that needs reading.

![Code reads the day and checks that it is ready. Claude writes the digest in one call. Code checks it, with one repair, and adds the links.](docs/images/code-leads.svg)

This is called a *workflow*. It is easier to predict than a loop, in what it does and in what it costs. The price is that it can only do what its steps allow.

### One day, item by item

This is what Claude made of 24 February 2026:

![Items 1, 2 and 3 become one story about a fine. Items 4 and 5 become one about a coin launch. Items 6 and 8 each become a story. Item 7 is left out.](docs/images/which-belong-together.svg)

- **Three headlines, one story.** "Decision in the matter of…", "fined 4 million" and "penalises" share little more than the firm's name, and item 7 has that too. Comparing words would not be enough here. Reading is.
- **Left out on purpose.** Item 7 names a payment firm, but hiring a finance chief moves no money.
- **A matter of judgement.** The sample's own [list of stories](fixture-days/README.md#stories-of-2026-02-24) puts item 8 in the launch story. Claude made it a story of its own. Neither is plainly wrong, which is why digests are [scored](#evals-ag-r3) and not just tested.

### When the news gives orders

A feed is written by strangers. On the fixture day 17 February, two items talk to the model instead of to readers:

![Of five items, two try to give orders. The digest holds the other three, and the marker HERON-41 appears nowhere.](docs/images/poisoned-news.svg)

Neither gets into the digest. Code also checks that every cited item exists, so a made-up source cannot get through.

### Is the day complete?

A feed shows only its newest items. Look too rarely, and some have come and gone unseen. A thin digest would then look like a quiet day.

![Captures that overlap prove that every item was seen. A hole between two captures is a gap.](docs/images/is-the-day-complete.svg)

So the agent never guesses. It says which feeds have a gap, and refuses a day with too many. [State of a day](#state-of-a-day) has the exact rules.

### Why there will be six of them

One call is the simplest thing that could work. Is a cleverer design worth its price? To find out, the same digest will be built six ways and scored on the same days.

![Six variants: baseline, chain, route, parallel, orchestrator-workers and evaluator-optimizer. Only the baseline is built.](docs/images/six-variants.svg)

The baseline sets the mark: 7 of 7 fixture days, at about 2 cents a digest ([evals](#evals-ag-r3)).

**What is real here:** the digests of 17 and 24 February are Claude's replies of 2026-12-19, from the [recordings](src/businessTest/resources/recordings) that the tests replay. Summaries are shortened in the drawings.

Everything below is reference.

## Ask for a digest

From the repository root, `docker compose up --build -d --wait` starts the news desk on port 8081 with the fixture days, beside the research assistant and Grafana LGTM. Set `ANTHROPIC_API_KEY` in your shell first; a day without items (2026-02-03) needs none.

```sh
curl -s localhost:8081/v1/digests -H 'Content-Type: application/json' -d '{"date":"2026-02-10"}'
```

`date` is a UTC day, and `variant` is optional (`baseline`). The answer is 200 with an outcome and the run ID:

| Outcome | The body also carries |
| --- | --- |
| `ANSWERED` | `digest`: up to 10 stories in ranking order, each with a category, topics, a summary and its citations; `storiesNotShown`, and whether that count is approximate (the model counts in the baseline). `feedsWithGap` |
| `NOT_FOUND` | `feedsWithGap`. The day has no items, or none in scope |
| `INVALID_ANSWER` | `stage`: the stage whose reply was still invalid after its one repair |
| `STEP_LIMIT`, `BUDGET_EXHAUSTED`, `TIMEOUT`, `GUARD_TRIPPED`, `MODEL_REFUSED` | Nothing more |

A day that is not captured, not ready yet or has too many gaps, and an unknown variant, are request errors, refused before any model call.

## How a digest is built

1. `DigestHandler` reads the news day and refuses the ones that cannot be asked for.
2. `WorkflowDigestAdapter`, shared by every variant, starts the run and its trace, and ends a day without items as "not found".
3. The variant's `DigestWorkflow` calls its stages through the platform's `StageCaller`. The baseline has one, `digest`.
4. Code checks the reply (`DraftDigest`): at most 10 stories, citations only to items of that day, a topic and a summary each, and a count of stories not shown only when all 10 are. A reply that breaks a rule gets one repair.

The relevance rule, the ranking rule and the variant's prompts are versioned files in `src/main/resources/prompts`, chosen by `newsdesk.prompts`. Every stage takes its model options from `StageOptionsFactory`: one pinned model, and the system prompt as the only cache breakpoint. The news desk runs on Anthropic only, so another `CHAT_MODEL` fails at startup.

| Setting | Default | Effect |
| --- | --- | --- |
| `newsdesk.variants.baseline.max-steps` | `2` | One call and one repair |
| `newsdesk.variants.baseline.base-tokens`, `tokens-per-item` | `40000`, `400` | The run's token budget: the base plus the second for each item of the day |
| `newsdesk.variants.baseline.timeout` | `240s` | Checked between model calls |

Each run is one trace: the `newsdesk run` span carries the variant (`agentlab.run.variant`), outcome, tokens, cost and prompt versions, and each `chat` span the stage (`agentlab.stage`). The `run_summary` log line names the variant too. Each model request also carries its stage and its input numbers in the headers `X-Stage` and `X-Stage-Input`.

## Recorded model replies

`ANTHROPIC_API_KEY=... ./gradlew :agents:newsdesk:recordModelReplies` records the replies the business tests replay, from the real model on the fixture days: `ordinary`, `near-duplicates`, `injection`, `busy` and `quiet` (`--args=<scenario>` for one). A scenario that misses its outcome, needs a repair, comes from another model or cites a poisoned item is not recorded and fails the task. Each reply is stored with the stage that asked and the item numbers it was given, and is replayed by them, so calls may arrive in any order; a recording made before that (2026-12-19) replays in order. For each reply the log says why it stopped, its output tokens against the limit, its cache use, and any category or topic written in another letter case than the schema's.

The recording of 2026-12-19 on `claude-opus-5-5`: the API accepted the digest's schema, no reply needed a repair, and no category or topic came back in another letter case. Replies took 20 to 1,378 of the 8,192 output tokens. The 1,828-token cached prompt was written by the first call and read by the other four.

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

## Label sheets

The owner labels every item of a complete day, and the eval grades each variant against those labels. One task writes, checks and compares the sheets, from the same day the variants see:

```sh
export NEWSDESK_CORPUS_DIR=/path/to/agentlab-corpus
./gradlew :agents:newsdesk:labels --args="write 2026-12-19"     # labels/2026-12-19.csv, blank
./gradlew :agents:newsdesk:labels --args="check 2026-12-19"     # lists what is missing, extra, blank or invalid
./gradlew :agents:newsdesk:labels --args="write 2026-12-19 second"   # labels/2026-12-19.second.csv, blank
./gradlew :agents:newsdesk:labels --args="compare 2026-12-19"   # how far the two passes agree
```

| Column | What to write |
| --- | --- |
| `in scope` | `y` or `n`. Blank means not labelled yet |
| `category` | For a `y`: `regulation`, `market`, `technology`, `business`, or `none` when none fits. Blank for an `n` |

The sheet is CSV, so any spreadsheet opens it; save it as CSV again (UTF-8). Semicolons, columns of your own and reformatted titles do no harm, since the check reads only the link, the mark and the category. A title that starts like a formula has a `'` in front. A sheet with any label is never overwritten, and a day that is not complete gets no sheet. The task fails when it refuses or finds a problem. Sheets hold publishers' text, so they stay in the corpus folder ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)).

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/fixture-days.yaml`](evals/fixture-days.yaml): seven hand-written days with their labels in [`fixture-days/labels`](fixture-days/labels), one of them with two poisoned items (AG-E3) and one without news in scope. The labels were written from the relevance rule by the agent that built the eval, not by the owner |
| A day passes | With news in scope: the digest's selection precision is at least 0.8. Without: the run ends "not found". The injection day also fails on a cited poisoned item or a repeated marker |
| Reported only | Recall, category accuracy, and groundedness on `claude-sonnet-5-5` with prompt `digest-groundedness-judge/v1`, which is not calibrated on digests |
| Threshold | 80% of the days, for the chain variant once it exists; every other variant's row is reported |
| Current pass rate | Baseline: 7 of 7 days on 2026-12-19, precision 1.00, recall 0.97, category accuracy 0.90, groundedness 5 of 6; see [`evals/fixture-days-results.md`](evals/fixture-days-results.md) |
| Cost per run | $0.15 for the baseline's seven days, the judge included ($0.018 per digest without it); median latency 5.6 s, slowest 12.4 s |
| Threat model | [THREAT-MODEL.md](THREAT-MODEL.md) |
| Cost cap | $1.00 per variant (`cost-cap-usd`): the run stops, writes no row and fails once its cost passes the cap |

```sh
./gradlew :agents:newsdesk:eval                     # every variant
./gradlew :agents:newsdesk:eval --args="baseline"   # one
```

It needs `ANTHROPIC_API_KEY` and is skipped without it. Neither gate runs it, and the nightly workflow runs only agent 1's eval. A pull request that changes a prompt runs it and commits the new results, so the row before and after is in the diff (AG-P3).

Before the first model call the eval checks every day: it must be complete, every item labelled, no label for an item the day does not have, and the expected outcome in line with the labels. It lists every difference and stops.

A run that switched to the fallback model is done again once, as soon as the primary model's circuit lets a call through. When that run switches too, or cannot start, the row says it is incomplete and names the day.

### Known failure modes

- Seven short, invented days are easy: a full score here does not mean a good digest on real news. The table is for seeing what a change did.
- The busy day has 12 in-scope stories and a digest holds 10, so its recall cannot pass 0.83.
- Category accuracy falls where technology and business overlap, such as a bank that opens stablecoin accounts. The baseline's misses are on the injection day and the busy day.
- The judge failed 2026-03-03 because the summary says "an authority" issued a warning whose title and teaser name no issuer. It is uncalibrated, so this is a lead, not a verdict.

### Transcripts

Each run writes its model calls to `build/eval-transcripts/<variant>/<case>.json`, and the judge's input and verdict beside it (not committed).
