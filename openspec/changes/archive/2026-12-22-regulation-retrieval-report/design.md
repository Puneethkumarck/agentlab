# Design

## Context

`EvalDatasets` (`platform-eval`) reads questions strictly: a field it does not know is an error. It has no field for provisions, and another agent's work builds on it at the same time. The team Slack agent keeps its answer key in a file beside the questions, matched by ID, and checks it in a unit test.

Search ranks paragraphs, articles without paragraphs, and points only where a paragraph is too long for the embedding model. So most points can never be results themselves. A paragraph that is too long is also a result under its own address, found by the words outside its points; its text is still shown whole, so it counts for each of its points.

## Goals / Non-Goals

**Goals:** labels that later issues can trust, and numbers that say what the graph has to add.

**Non-Goals:** a pass mark for search; a test that compares the committed report with a fresh run.

## Decisions

- **Two files.** `evals/questions.yaml` in the platform's form, `evals/must-cite.yaml` as the key by ID. `platform-eval` does not change.
- **The dataset's settings come from the later issues:** $3 per run (#247), 80% and the loop with the graph as the gated variant (#249).
- **Found means "is it or contains it".** Decided here, before any number exists. The reader of a paragraph has read its points. #247 can use the same rule for citations.
- **One search for each question, with room for both lists.** Each way of searching gives at most 20 results, so 40 merged results hold both lists whole. Their ranks, which each result carries, give meaning alone and words alone. No new SQL.
- **The committed report is not asserted.** The quantised model's numbers can differ between processors (ADR-0003). Counting and rendering are plain code with unit tests on ranks set by hand.
- **Quotes are checked on the parser's output**, which is what the agent stores and shows, not on the raw file.
- **Deciding questions follow from the law's references** ("Articles 22, 23 and 24(3) shall apply to…") and, for one, from a defined term, and are committed before the first report. A label changed later is named in the pull request with its reason.
- **The report is a program in the `eval` source set**, as in the other agents, on a throwaway Postgres. It has no key gate because it costs nothing, and neither gate runs it because it writes a file.

## Risks / Trade-offs

- An agent wrote the questions and labels, and nobody has checked them → the README says so until a person has. The quotes prove that a provision says something, not that it is the right one.
- A question may be answered well with other provisions than those listed → #247 allows a changed label, with the reason in the pull request.
- "Shares no telling words" is a judgement no test can make → the report shows where the words did find it, once the word search works (#261).
