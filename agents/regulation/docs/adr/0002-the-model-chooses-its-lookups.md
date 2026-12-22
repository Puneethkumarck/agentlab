# The model chooses its lookups, also for simple questions

The Agent Engineering Standards ask for the simplest thing that works: an agent only where the steps cannot be fixed in advance (AG-M1), no loop around single-shot tasks (AG-L5), and several searches only for comparison or research questions (AG-C8). The regulation assistant runs a tool loop for every question. The owner asked for an agentic design, and one search is often not enough here: an article on redemption sends the reader to the reserve rules, those to a definition, and a comparison of two acts needs both. Which steps are needed shows only while reading.

To know what that costs, the agent has three variants on the same questions: one search and one model call, a loop with search only, and the loop that also follows references and defined terms (the default). Which cases decide was fixed before the first run: questions whose answer needs a second provision that shares no telling words with the question. If the default is not better on those, this decision is open again.

## Considered options

- **A classifier that sends simple questions down a cheap path.** It needs its own model call and evals, and a wrong guess loses the answer. Not before the comparison shows the money it would save.
- **A fixed workflow (search, follow, check, answer).** Agent 2 already covers workflows. It would follow references that a question does not need. Rejected.

## Consequences

- A simple question costs several model calls. The README shows what each variant costs.
- The model proposes and code decides: every lookup goes through the platform's limits, and only provisions the model was given in full in the same run can be cited.
