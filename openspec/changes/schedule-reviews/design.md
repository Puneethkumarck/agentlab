# Design

## Decisions

- **Only reviews are stored.** The state of a question and its due time are computed from its reviews on every read. There are about 30 questions, so this is cheap, and a change of the algorithm needs no migration.
- **`Fsrs7` keeps the parameter numbers of the original,** so that a later version can be compared line by line. It computes in `double`; the original uses `float`. The tests chain 24 questions of 12 reviews and allow 0.1% difference, or one second for an interval: below a second, the rounding of `float` shows.
- **The interval is found by bisection.** The original uses Newton steps and falls back to bisection. The chance of remembering only falls with time, so bisection always works, in fewer lines.
- **Bounds of 10 minutes and one year** are ours, and stand outside the algorithm. The state is not changed by them.
- **An asking is a question with a number:** the learner's nth review of it. Reading the next question stores nothing, so reading twice gives the same. The primary key (learner, question, number) lets one of two answers through.
- **An answer must be for a question that can be asked now:** due, or new with its prerequisites reviewed. Otherwise a client could answer the next number at once.
- **A new question** comes from the first concept in the order of the course whose needs all have a review.

- **An answer takes the learner's lock,** the one of forking and deleting. Otherwise an answer beside "delete everything" could leave a review behind.
- **Ratings and askings are not converted:** a rating sent as a number is refused, because 1 is `AGAIN` in FSRS and would be `HARD` by position.

## API

| Request | Reply |
| --- | --- |
| `GET /v1/learners/{learner}/questions/next` | `question` (ID, concept, text, asking), or `nextDueAt` when nothing is due |
| `POST /v1/learners/{learner}/questions/{question}/reviews` with `asking` and `rating` | 201 with `reviewedAt` and `dueAt`; 404 `AGL-COA-0207` (no such question); 409 `AGL-COA-0208` (already answered); 409 `AGL-COA-0209` (not to be answered now) |

## Risks

- A review of a question that the course no longer has is kept and ignored.
- A learner can rate themselves too well until #275.
