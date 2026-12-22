# Study coach error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-coa-0001"></a>AGL-COA-0001 | 200 | `INVALID_ANSWER`: the model's reply broke the rules, and so did its one repair, such as naming a concept it did not read, or giving words that are not in the learner's answer. The reply is not returned. |
| <a id="agl-coa-0002"></a>AGL-COA-0002 | 503 | Both models failed. Try again later. `details.errors.runId` holds the run ID. |
| <a id="agl-coa-0003"></a>AGL-COA-0003 | 400 | The request was malformed or failed validation: a learner's name that is not 1 to 64 lower-case letters, digits and hyphens or starts with a hyphen, a session or memory ID that is no UUID, a message that is blank or longer than 2,000 characters, material longer than 12,000, a NUL character in either, or a turn number or an asking below 1. An answer to a question has the limits of a message. `details.errors` names the fields. A wrong path, method or content type, or an `Accept` without JSON, carries this code with its own HTTP status (404, 405, 415 or 406). The error itself is always JSON. |
| <a id="agl-coa-0004"></a>AGL-COA-0004 | 500 | Any other internal failure, such as a Postgres that cannot be reached. The same code comes back when Anthropic refuses the request, for example because `ANTHROPIC_API_KEY` is missing or wrong, and when a turn could not be stored; the log says which. |
| <a id="agl-coa-0005"></a>AGL-COA-0005 | 200 | `NOT_FOUND`: the course does not cover some part of the message. `reply.missingPart` names it. The turn is stored. |
| <a id="agl-coa-0006"></a>AGL-COA-0006 | 200 | `STEP_LIMIT`: the run used all its model calls. |
| <a id="agl-coa-0007"></a>AGL-COA-0007 | 200 | `BUDGET_EXHAUSTED`: the run used all its tokens. |
| <a id="agl-coa-0008"></a>AGL-COA-0008 | 200 | `TIMEOUT`: the run took too long. |
| <a id="agl-coa-0009"></a>AGL-COA-0009 | 200 | `STAGNATED`: the model asked for the same concept twice in a row. |
| <a id="agl-coa-0010"></a>AGL-COA-0010 | 200 | `GUARD_TRIPPED`: the message, the material or the reply held an instruction to the model or personal data, or a guard failed or took too long. |
| <a id="agl-coa-0011"></a>AGL-COA-0011 | 200 | `MODEL_REFUSED`: the model declined to answer. |
| <a id="agl-coa-0200"></a>AGL-COA-0200 | 404 | The course has no concept with this ID. `GET /v1/concepts` lists them. |
| <a id="agl-coa-0201"></a>AGL-COA-0201 | 404 | The learner has no session with this ID. A session of another learner gets the same reply. |
| <a id="agl-coa-0202"></a>AGL-COA-0202 | 409 | The learner has an open session. `details.errors.openSession` holds its ID. Go on with it, or close it first. |
| <a id="agl-coa-0203"></a>AGL-COA-0203 | 409 | The session is closed, so it takes no more turns. Open another one, or fork it. |
| <a id="agl-coa-0204"></a>AGL-COA-0204 | 409 | A turn is running in this session or, for a fork, in the session that is open; the message names it. Everything about a learner can only be deleted when none of their turns runs. Wait for its reply. After a crash, a session is free again within three minutes. |
| <a id="agl-coa-0205"></a>AGL-COA-0205 | 404 | The session has no turn with this number, so it cannot be forked after it. Reading the session shows its turns. |
| <a id="agl-coa-0206"></a>AGL-COA-0206 | 404 | The learner has no memory with this ID. A memory of another learner gets the same reply. |
| <a id="agl-coa-0207"></a>AGL-COA-0207 | 404 | The course has no question with this ID. Get the next question to see which one to answer. |
| <a id="agl-coa-0208"></a>AGL-COA-0208 | 409 | This asking has its answer already, and that one counts. |
| <a id="agl-coa-0209"></a>AGL-COA-0209 | 409 | The question is not to be answered now: it is not due, its concept needs another one first, the asking has not come yet, or everything about the learner was deleted while the answer was checked. Get the next question. |

A code with status 200 is the `errorCode` of a run that ended without an answer. Except after `NOT_FOUND`, nothing of the turn is stored, so the same message can be sent again. After an answer to a question, nothing is stored either, and the question stays due.

The model gets errors of its own from the tools, which no caller sees: `AGL-COA-0102` (no such concept), `0106` (no such tool), `0107` (the tool failed) and `0108` (the reply broke the rules).

A course that cannot be read, or that contradicts itself, has no code: the agent does not start, and its log says why.
