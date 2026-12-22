# Design

## Decisions

- **Marking is a run of its own,** outside any session and any loop: one model call and at most one repair, 30,000 tokens, 60 seconds. It uses the platform's stage caller, so budget, guards, fallback, audit and trace are those of a turn.
- **The model never sees or gives a rating.** It gets the question, the numbered key points and the answer. It does not get the hint, the earlier reviews or the learner.
- **The words must be in the answer.** They are compared without regard to case, spacing and the shape of quote marks. Other words are a broken reply: the model may repair it once, and then nothing is stored. The alternative, to count such a key point as missed, would lower a rating because of the model's mistake.
- **An asking that was taken up has a row** (`coach.asking`): when an answer arrives, before the model is called, and when the hint is asked for. It records the hint. It also makes a deletion win over an answer that is still being marked: the row is gone, or has another ID when it was made anew, so the review is not stored.
- **The question is checked twice,** before the model call, so that a refused answer costs nothing, and again under the learner's lock when the review is stored.
- **The answer's text is not stored.** Nothing needs it, and it is the learner's. The reply holds the words that made each key point.
- **Effort is the default,** as for turns. The eval (#278) will show whether low is enough.

## API

| Request | Reply |
| --- | --- |
| `POST …/questions/{question}/answers` with `asking` and `answer` | 200 for every run that ended: `outcome`, `runId`, and `review` or `errorCode` |
| `POST …/questions/{question}/hint` with `asking` | 200 with the hint; the same again when asked twice |

Refusals keep their codes (`AGL-COA-0207` to `0209`).

## Risks

- **A model can be talked into a mark.** Code checks that the words are the learner's, not that they mean the key point. The learner only cheats themselves; the eval measures how often it happens.
- **An answer about prompt injection can look like one to the guard.** The run then ends with `GUARD_TRIPPED`, and the question stays due.
