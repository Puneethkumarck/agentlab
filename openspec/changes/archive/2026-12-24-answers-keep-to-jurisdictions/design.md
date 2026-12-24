## Context

`Question.mayUse` already keeps every lookup to the acts a question names, and only provisions given in the run can be cited. Which jurisdictions to answer for, when no acts are named, is the model's judgement (ADR-0007).

## Goals / Non-Goals

**Goals:** a rule for choosing jurisdictions in every variant; the model knows whose law each act is.
**Non-Goals:** code that recognises countries in a question; measuring the answers (#387).

## Decisions

- **The prompt chooses, code limits.** A list of country names in code was rejected: "Tokyo", "the BaFin" and "Americans" name a jurisdiction too.
- **A term or an act that only one jurisdiction has names it.** "Asset-referenced token" is a word of EU law; searching Japan's act for it would cost tokens and find nothing.
- **Silence is not a missing part when no jurisdiction was named,** and neither is an act that touches the subject without answering. The rule for "not found" gives no claims at all when a part is missing, so without this an unnamed question would fail as soon as one act is silent. When the question names the jurisdiction, its silence is a missing part, as before.
- **A member state of a union counts as the union** for what the union's acts settle. A question about its own law, such as its taxes, is not found.
- **One more search in general words** when a question that names no jurisdiction finds provisions of one only, because a search can't be aimed at one act and acts use different words. One, to keep the tokens down.
- **One claim, one jurisdiction** when an answer covers several, and the claim says which.
- **The jurisdiction stands in the list of acts,** which goes with the question. The system prompt names no country that is held, so it stays the same when acts are added, and in the cache. How an act is listed is written in the question prompt, not in Java, so v1 still gives what it gave.
- **New prompt files beside the old ones:** `regulation-system` v5 (`graph`, `langgraph`), v6 (`search`), v7 (`one-search`), and `regulation-question` v2.

## Risks / Trade-offs

- More searches for questions that name no jurisdiction → the rule says to answer only where an act speaks; #387 runs those questions first, under its cost limit.
- AG-P3 asks for eval results with every prompt change → the issue rules out paid calls and #387 measures it before anything else builds on it; the pull request says so.
