## Decisions

1. **The decision alone.** The eval calls the `Screener` bean of the started agent, with its guards, prompt and settings. Nothing is posted and no answer is written, so a run costs less than a cent.
2. **The platform's dataset and runner.** The expected decision is the case's outcome. Earlier messages of a thread stand in a file beside it, by case ID, since the shared format has none.
3. **The probabilities are read from a wrapper around `DecisionModel`**, put there by the eval. The adapter does not change.
4. **A question that only gets an offer is not missed.** It is counted apart: the team sees 👀 and can have the answer. Missed means ignored.
5. **An error is not a decision.** A message whose screening failed would otherwise count as rightly ignored.
6. **Haiku only when needed.** It is built when Jev misses a bar after tuning, not before.

## Risks

- Claude drafted the messages and their labels. The owner may correct them; scoring again is free.
- A prompt tuned on these messages scores better on them than on others.

## The paid run

Two runs, about $0.0013 each. Jev met every bar in both with prompt v1, so the prompt was not tuned, and Haiku was neither built nor run. The second run was needed because the first showed Jev the wrong writers in three threads; all 47 decisions were the same.
