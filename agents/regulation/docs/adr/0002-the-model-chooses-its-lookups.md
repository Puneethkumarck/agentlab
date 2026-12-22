# The model chooses its lookups, also for simple questions

The Agent Engineering Standards ask for the simplest thing that works: an agent only where the steps cannot be fixed in advance (AG-M1), no loop around single-shot tasks (AG-L5), and several searches only for comparison or research questions (AG-C8). The regulation assistant runs a tool loop for every question. The owner asked for an agentic design, and one search is often not enough here: an article on redemption sends the reader to the reserve rules, those to a definition, and a comparison of two acts needs both. Which steps are needed shows only while reading.

To know what that costs, the agent has three variants on the same questions: one search and one model call, a loop with search only, and the loop that also follows references and defined terms (the default). Which cases decide was fixed before the first run: questions whose answer needs a second provision that shares no telling words with the question. If the default is not better on those, this decision is open again.

## Considered options

- **A classifier that sends simple questions down a cheap path.** It needs its own model call and evals, and a wrong guess loses the answer. Not before the comparison shows the money it would save.
- **A fixed workflow (search, follow, check, answer).** Agent 2 already covers workflows. It would follow references that a question does not need. Rejected.

## Consequences

- A simple question costs several model calls. The README shows what each variant costs.
- The model proposes and code decides: every lookup goes through the platform's limits, and only provisions the model was given in full in the same run can be cited.

## Measured on 22 December 2026

Three runs of each variant on 37 questions with three acts; a question counts as passed at two of three. The whole report is in [`evals/comparison.md`](../../evals/comparison.md).

| Variant | All questions | Deciding questions | Cost per question | Median time |
| --- | --- | --- | --- | --- |
| One search and one model call | 19 of 37 | 3 of 11 | $0.042 | 4.2 s |
| A loop with search only | 37 of 37 | 11 of 11 | $0.040 | 8.0 s |
| A loop that also follows references and terms (the default) | 37 of 37 | 11 of 11 | $0.041 | 8.6 s |

- **The loop is worth it.** One search costs the same and fails half of the questions. That the model chooses its lookups stands.
- **The graph is not better on the deciding questions,** so by the rule above the choice of default was open again, for the owner to decide.
- **This does not show that the graph is useless.** Both loops pass everything, so the questions may be too easy to tell them apart.

**Decided by the owner on 22 December 2026: the default stays the loop with the graph.** The measurement does not favour it. Agentic graph RAG is what the owner asked this agent to be, and it costs and takes about the same. The usual practice would be the simpler loop with search only, which stays one setting away (`REGULATION_VARIANT=search`). Measure again when harder questions, or a question from use, tell the two apart.
