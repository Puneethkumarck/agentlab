## Context

The baseline returns a whole digest in one call, checked by `DraftDigest`. The other variants split the work. Here one writer writes the whole digest and a second prompt reads it.

## Goals / Non-Goals

**Goals:** a loop that always ends, an answer whenever one valid draft exists and no limit was hit, and a verdict that can be read in the trace and the results table.

**Non-Goals:** several editors, an editor that rewrites, tuning the pass mark.

## Decisions

**D1. Three stages:** `draft`, `edit`, `rewrite`. At most `draft edit rewrite edit rewrite edit`. Code decides after each `edit`: at or above the pass mark, or after the second rewrite, the loop ends. The last draft is scored too, since the best one is the answer.

**D2. The writer has one system prompt** for drafting and rewriting, so a rewrite reads the cached prompt. A rewrite gets the day's items, the last draft and the editor's changes.

**D3. The editor gets the day's items and the draft.** It needs the items to see a missing story, a wrong order or a claim no teaser makes. So it also sees the items aimed at it; they are fenced as data, as everywhere.

**D4. The draft and the changes are fenced too.** They are model text made from strangers' text, so an instruction could travel in them. The changes are advice within the writer's rules, not orders.

**D5. Placeholders are filled in one pass.** Three texts go into one prompt. Filling them one after another would let an item that holds `%DRAFT%` be filled itself.

**D6. A draft with nothing in scope is not scored.** There is no story to score. As the first draft it ends the run "not found", since a quiet day is a correct answer. As a rewrite it ends the loop, and the best scored draft is the answer: a change must not be able to talk the writer into dropping a whole day.

**D7. Every draft and every review is checked.** A draft follows the baseline's rules. A review has a score from 1 to 10 and, below 10, at least one change. One still invalid after its repair ends the run `INVALID_ANSWER` at its stage, also in a rewrite, as #102 asks.

**D8. Best draft:** the highest score, the latest on a tie.

**D9. The verdict travels with the answer.** `DigestRun.Answered` holds an optional `EditorVerdict` (passed, score, rewrites). The adapter puts it on the run span; the body does not show it. The eval target notes it per day for a grader that only measures.

**D10. Each call is one checkpoint.** Its input names the draft it is about (`drafts=1`), so the second review is never taken for the first even when both drafts are the same text. A resumed run replays the loop from the checkpoints and calls the model for what is missing.

**D11. Limits.** Steps: six calls and a repair for each, 12, and for a resumed run also the calls whose answers it cannot reuse, as in the parallel variant. Tokens: 150,000 plus 1,200 per item, since an item is sent up to six times and in repairs. Timeout 600 s. The pass mark starts at 8, in the configuration, and is tuned on the development day.

## Risks / Trade-offs

- [The editor is the same model as the writer and may like its work too much] → the pass rate in the results table shows it.
- [An editor's change may be wrong and make a draft worse] → the best-scoring draft is the answer, not the last.
