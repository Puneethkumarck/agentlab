# News desk error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-nws-0001"></a>AGL-NWS-0001 | 200 | Invalid answer: after its one repair, a stage's reply still broke its schema or the digest's rules. `stage` names the stage. The rules are at most 10 stories, each with a topic, a summary and at least one citation, only items of that day, no item twice in a story, and a count of stories not shown only when all 10 are. The response carries the run ID and no digest. |
| <a id="agl-nws-0002"></a>AGL-NWS-0002 | 503 | The model is unavailable: the primary model, after up to 3 retries on a 429, 5xx or timeout, and then the fallback model (`agentlab.model.fallback-ids`) with the same retries, both failed. `details.errors.runId` holds the run ID. Retry later. |
| <a id="agl-nws-0003"></a>AGL-NWS-0003 | 400 | The request was malformed or failed validation, such as no `date` or one that is not a date. No model call is made. A wrong path, method or content type, or an `Accept` without JSON, carries this code with its own HTTP status (404, 405, 415 or 406); the error itself is always JSON. |
| <a id="agl-nws-0004"></a>AGL-NWS-0004 | 500 | Any other internal failure, including a corpus that cannot be read and a model request the provider rejected with a 4xx other than 429 (our own configuration), which is neither retried nor sent to the fallback model. |
| <a id="agl-nws-0005"></a>AGL-NWS-0005 | 200 | Not found: the day has no items, or none is in scope. A quiet day is a correct answer. The response carries the run ID and the feeds with a gap, and no digest. |
| <a id="agl-nws-0006"></a>AGL-NWS-0006 | 200 | Step limit: the run took its maximum model calls (`newsdesk.variants.<variant>.max-steps`, 2 for the baseline) without a valid digest. The response carries the run ID and no digest. |
| <a id="agl-nws-0007"></a>AGL-NWS-0007 | 200 | Budget exhausted: the run's model calls used its token budget (`base-tokens` plus `tokens-per-item` for each item of the day). A reply that crosses it ends the run even when it is valid. The response carries the run ID and no digest. |
| <a id="agl-nws-0008"></a>AGL-NWS-0008 | 200 | Timeout: the run reached its wall-clock limit (`newsdesk.variants.<variant>.timeout`, 240 s for the baseline), checked between model calls. The response carries the run ID and no digest. |
| <a id="agl-nws-0010"></a>AGL-NWS-0010 | 200 | Guard tripped: an output guard refused a model reply, for an injection marker or for PII or a secret, or the guard failed or took longer than `agentlab.guard.timeout` (default 1 s). Feed text does not pass the input guard. The response carries the run ID and no digest; the audit log names the guard and its rule. |
| <a id="agl-nws-0011"></a>AGL-NWS-0011 | 200 | Model refused: the model declined (`stop_reason: refusal`). The run is not repaired and not sent to the fallback model. The response carries the run ID and no digest. |
| <a id="agl-nws-0200"></a>AGL-NWS-0200 | 400 | Not captured: the date lies before the first capture, or no capture was taken on or after it. No model call is made. |
| <a id="agl-nws-0201"></a>AGL-NWS-0201 | 409 | Not ready yet: the day has not ended or still has a gap, and its deadline (`newsdesk.news-day.deadline`, 48 h after the day ends) has not passed. Ask again later. No model call is made. |
| <a id="agl-nws-0202"></a>AGL-NWS-0202 | 400 | Too many gaps: more than the allowed share of the day's feeds (`newsdesk.news-day.max-gap-share`, default half) had a gap at the deadline. `details.errors.feeds` names them. The day stays refused. No model call is made. |
| <a id="agl-nws-0203"></a>AGL-NWS-0203 | 400 | Unknown variant; the message names the ones that exist. No model call is made. |

AGL-NWS-0009 (stagnated) is never sent: no variant calls tools, so no step can repeat a tool call.
