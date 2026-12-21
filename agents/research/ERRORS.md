# Research agent error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-res-0001"></a>AGL-RES-0001 | 200 | Invalid answer: after its one repair (AGL-RES-0108), the model's final answer still broke its rules, or it still gave none. The rules are answer text, at least one citation, and only citations to sources fetched in the run. A not-answerable answer may carry no answer text or citations beside the missing part, and the missing part is at most 200 characters. The response carries the run ID and no report. |
| <a id="agl-res-0002"></a>AGL-RES-0002 | 503 | The model is unavailable: the primary model, after up to 3 retries on a 429, 5xx or timeout, and then the fallback model (`agentlab.model.fallback-ids`) with the same retries, both failed. `details.errors.runId` holds the run ID. Retry later. |
| <a id="agl-res-0003"></a>AGL-RES-0003 | 400 | The request was malformed or failed validation (such as an empty question, or one over 2,000 characters); `details.errors` names each field. No model call is made. A wrong path, method or content type carries this code with its own HTTP status (404, 405, 406 or 415). |
| <a id="agl-res-0004"></a>AGL-RES-0004 | 500 | Any other internal failure, including a model request the provider rejected with a 4xx other than 429 (our own configuration), which is neither retried nor sent to the fallback model. |
| <a id="agl-res-0005"></a>AGL-RES-0005 | 200 | Not found: some part of the question cannot be answered from the sources. The response carries the run ID and `missingPart`, and no report. |
| <a id="agl-res-0006"></a>AGL-RES-0006 | 200 | Step limit: the run took its maximum steps (`research.run.max-steps`, default 10) without a final answer. The response carries the run ID and no report. |
| <a id="agl-res-0007"></a>AGL-RES-0007 | 200 | Budget exhausted: the run's model calls used its token budget (`research.run.token-budget`, default 60,000). The response carries the run ID and no report. |
| <a id="agl-res-0008"></a>AGL-RES-0008 | 200 | Timeout: the run reached its wall-clock limit (`research.run.timeout`, default 120 s), checked between model calls. The response carries the run ID and no report. |
| <a id="agl-res-0009"></a>AGL-RES-0009 | 200 | Stagnated: two steps in a row asked for the same set of tool calls, with the same names and arguments. The response carries the run ID and no report. |
| <a id="agl-res-0010"></a>AGL-RES-0010 | 200 | Guard tripped: an input guard refused the question before any model call, or an output guard refused a model reply before its tools ran. A guard refuses on an injection marker or on PII or a secret, and a guard that errors or takes longer than `agentlab.guard.timeout` (default 1 s) refuses too. The response carries the run ID and no report; the audit log names the guard and its rule. |
| <a id="agl-res-0011"></a>AGL-RES-0011 | 200 | Model refused: the model declined the question (`stop_reason: refusal`). The run is not repaired and not sent to the fallback model. The response carries the run ID and no report. |

## Tool error results

These codes never reach an HTTP client. When a tool call fails, the model receives `{"error":{"code","message","fix"}}` as the tool's result, and the run goes on.

| Code | Meaning |
| --- | --- |
| <a id="agl-res-0101"></a>AGL-RES-0101 | An argument is invalid: a blank query, title or place, an invalid article title, an unknown currency code, or a weather date before 1940-01-01 or more than 14 days ahead. |
| <a id="agl-res-0102"></a>AGL-RES-0102 | Nothing exists for the arguments: no Wikipedia page with that title, no place matching the name, or no rate for that pair and date. |
| <a id="agl-res-0103"></a>AGL-RES-0103 | The source is unavailable after retries (5xx or timeout). |
| <a id="agl-res-0104"></a>AGL-RES-0104 | The source rejected the request (4xx). |
| <a id="agl-res-0105"></a>AGL-RES-0105 | The source answered with something unusable. |
| <a id="agl-res-0106"></a>AGL-RES-0106 | The model called a tool this agent does not offer. |
| <a id="agl-res-0107"></a>AGL-RES-0107 | Any other tool failure; the message hides its detail. |
| <a id="agl-res-0108"></a>AGL-RES-0108 | The final answer broke its rules, its arguments could not be read, or the reply ended without one; the message says which. Sent once per run, so the model can repair it: as the `final_answer` result, or as a user message after a reply with no `final_answer` call. A second failure ends the run with AGL-RES-0001. |
