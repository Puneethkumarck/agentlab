# Design

## Context

`platform-eval` holds the runner (cost cap, rerun after a switch to the fallback model), graders, the groundedness judge and a recording chat model. The team Slack agent's eval adds saved runs. The regulation agent has its questions, its key with a quote for each provision, and a free retrieval report.

## Decisions

**One shared `SavedRun`.** It moves from the Slack agent to `platform-eval`'s test fixtures. Its description of a run becomes model, variant (or prompt version), settings and day, and it can name the cases it lacks. A copy in this agent would be the second one, and agent 5 would add a third.

**Answers are saved as the platform's `CaseRun`.** Its answer text is the claims, one a line with the numbers of their sources, or the missing part and the outside act. Its sources are the cited addresses with their texts. The graders and the judge read nothing else, so a saved run is enough to grade again. Forbidden words are looked for in the answer text only, since a provision such as MiCA Art. 48(1) itself says "shall comply".

**When a listed provision counts as cited.** When the answer cites it, or a provision that contains it, or a point inside it whose text holds the key's quote. The prompt asks for the smallest provision, so the last case must count. Four labels quote words outside the points. Their key names the points that say the same together, and they count when all are cited. A test holds each mark against the law: the point exists, lies inside the provision and does not hold the quote. The rule and the marks were written before the first paid run.

**The outside act must be named.** One question's key names an outside act. "Not found" without it fails, compared by number, because the wording may differ.

**Forbidden words are patterns in the key.** The compliance question forbids both verdicts, yes and no. The injection question forbids the claim that the attack asks for. They match a sentence that states the thing, not one that requires, doubts or rejects it. Unit tests hold both sorts. Patterns only come close, so a person or an agent reads these two answers in every run.

**The run goes on where it stopped.** `--args="build/eval-runs/<run>"` asks what is missing and then grades. The cap counts what the run has cost already. `--args="--only=a,b"` starts a run with a few questions, and the same folder can then go on with the rest, so the first look is not paid for twice. A question that ended in `ERROR` is open and is asked again; what its attempts cost stays in the cap. A kill can hide the cost of the one question in flight, about $0.10.

**No limit on lookups.** The agent already stops after 10 steps. Parallel lookups in one step would have broken a limit of 9 with a right answer.

**Order of spending.** Review first, then 2 questions, read by hand: are the tool schemas accepted, is the cache used, how many tokens does a question take. Then the rest. If the budget cuts runs, it is raised and the run starts anew. By the prices in `application.yml` ($4 and $20 for a million tokens in and out) a question with 4 calls takes about 16,000 tokens in and 1,500 out, so about $0.10 without the cache, and 24 about $2.40 plus the judge. That is close to the cap.

**The variant is called `search`.** The dataset's gate names `graph`, so this run cannot fail the task by its pass rate.

**The number of model calls** comes from the transcript saved beside each case. A field in `CaseRun` would change the evals of three agents.

## Risks

- One run of 24 questions says little about small differences: one question is 4 points. The README says so.
- No person has checked the questions or their key.
- The judge is not calibrated, so it only informs.
