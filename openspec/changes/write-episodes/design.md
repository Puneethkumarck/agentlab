# Design

## Decisions

- **Close first, write afterwards.** The session is closed in its own transaction. The model call runs outside any transaction, and nothing it does can keep a session open. Closing and opening wait for it, at most 60 seconds for each episode that is missing, because the next session's first turn needs the episode.
- **A session that closes owes an episode,** and the row counts how many attempts are left: 3. Opening and forking then take every session of the learner that owes one, use up one attempt of each, and write. Closing takes only those that were never tried, so closing twice changes nothing. A session that always trips a guard costs three attempts, not one at every opening. Sessions closed before this change owe nothing, so no learner pays for old ones at once.
- **Two requests at once** may both write the episode of one session. The first stored one counts. This costs a model call, and in return no opening returns before the newest episode was tried.
- **A deletion wins.** The insert selects the session's row with a lock. When everything about the learner was deleted meanwhile, there is no row, and nothing is stored. Deleting a session deletes its episode.
- **Turns of its own:** a fork starts with copies. Without a turn after them, it gets no episode, since the first session's says the same. With one, the model sees the copied turns too, as the learner did.
- **Input:** as for a summary: the last summary, the turns after it, the concepts they used, and never the material.
- **Checked by code:** every concept is in the course and named once, the next step is not empty, and the two texts have at most 500 characters. One repair. The platform's guards read the reply like any other. A text that Postgres cannot store is a wrong reply too, and any other failure to store is logged and never fails the request.
- **Not an episode's business:** what the learner said about themselves (memories need their words, ADR-0002) and how well they know something (reviews). The prompt says so; no code can check it.
- **Recall is one SQL statement** as in the regulation assistant (its ADR-0003): the learner's episodes ranked by exact vector distance and by BM25, 20 of each, fused with k = 60, five returned. The learner is in the first part of the statement, so other learners' words do not even weigh in the ranking. The embedding model is the same; the adapter is a copy until the backlog item shares it.
- **First turn** means that the session has no turn of its own, so the first new turn of a fork counts. Later turns find episodes with the tool.
- **No endpoint** shows episodes. The issue asks for none.

## Risks

- A reply can repeat what the material said, and the episode can take it over. It is fenced as data wherever it is shown, and passes the guards.
- Recall always finds something when there are episodes. The tool gives the date and the concepts, and the prompt says to use only what fits.
