# Regulation assistant error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-reg-0001"></a>AGL-REG-0001 | 200 | `INVALID_ANSWER`: the model's answer broke the rules, and so did its one repair, such as a citation to a provision the run did not give it in full. The answer is not returned. |
| <a id="agl-reg-0002"></a>AGL-REG-0002 | 503 | Both models failed. Try again later. `details.errors.runId` holds the run ID. A question sent with a `savedRunId` goes on where it stopped when the same one is sent again. |
| <a id="agl-reg-0003"></a>AGL-REG-0003 | 400 | The request was malformed or failed validation, such as search words that are blank, longer than 400 characters or longer than the embedding model reads, a question that is blank or longer than 2,000 characters, more than 20 `acts`, or a `savedRunId` that is not 1 to 64 letters, digits, hyphens or underscores. `details.errors` names the fields. A `savedRunId` is also refused when the variant in use saves no runs; `message` says so. A wrong path, method or content type, or an `Accept` without JSON, carries this code with its own HTTP status (404, 405, 415 or 406). The error itself is always JSON. |
| <a id="agl-reg-0004"></a>AGL-REG-0004 | 500 | Any other internal failure, such as a Postgres that cannot be reached. The same code comes back when Anthropic refuses the request, for example because `ANTHROPIC_API_KEY` is missing or wrong; the log says which. |
| <a id="agl-reg-0005"></a>AGL-REG-0005 | 200 | `NOT_FOUND`: the provisions do not answer some part of the question. `missingPart` names it, and `outsideAct` the law that would, when a provision points to one. |
| <a id="agl-reg-0006"></a>AGL-REG-0006 | 200 | `STEP_LIMIT`: the run used all its model calls. |
| <a id="agl-reg-0007"></a>AGL-REG-0007 | 200 | `BUDGET_EXHAUSTED`: the run used all its tokens. |
| <a id="agl-reg-0008"></a>AGL-REG-0008 | 200 | `TIMEOUT`: the run took too long. With a `savedRunId`, sending the same question again goes on from there. |
| <a id="agl-reg-0009"></a>AGL-REG-0009 | 200 | `STAGNATED`: the model asked for the same lookup twice in a row. |
| <a id="agl-reg-0010"></a>AGL-REG-0010 | 200 | `GUARD_TRIPPED`: the question or the answer held an instruction to the model or personal data, or a guard failed or took too long. |
| <a id="agl-reg-0011"></a>AGL-REG-0011 | 200 | `MODEL_REFUSED`: the model declined to answer. |
| <a id="agl-reg-0200"></a>AGL-REG-0200 | 400 | A search or a question named an act that is not held. The message lists the acts that are. |
| <a id="agl-reg-0201"></a>AGL-REG-0201 | 409 | The `savedRunId` belongs to another question, to the same one about other acts, or to a branch that the local command made. Send a new ID. No model call is made. |
| <a id="agl-reg-0202"></a>AGL-REG-0202 | 409 | A run with this `savedRunId` is still going. Send the same request again once it has ended, and you get its outcome. After a crash the ID is free again at most the run's timeout and `regulation.saved-runs.lease-margin` after the last saved step, 4 minutes by default. A run that was so slow that another request took its ID over also ends with this code. |
| <a id="agl-reg-0203"></a>AGL-REG-0203 | 503 | The agent has just started and is still storing the laws. Send the question, the search or the request for the acts again after the seconds that `Retry-After` names. No model call is made. `/actuator/health/readiness` says `UP` once the laws are stored. |

A code with status 200 is the `errorCode` of a run that ended without an answer.

The model gets errors of its own from the tools, which no caller sees: `AGL-REG-0101` (wrong argument), `0102` (no such provision), `0106` (no such tool), `0107` (the tool failed), `0108` (the final answer broke the rules) and `0109` (an act or a jurisdiction outside the question's limit).

A corpus that cannot be read has no code: the agent does not start, and its log names the file.
