# Research agent error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-res-0001"></a>AGL-RES-0001 | 200 | Invalid answer: the model's final answer broke its rules (no answer text, no citation, or a citation to a source not fetched in the run). The response carries the run ID and no report. |
| <a id="agl-res-0002"></a>AGL-RES-0002 | 500 | The model provider failed or could not be reached. |
| <a id="agl-res-0003"></a>AGL-RES-0003 | 400 | The request was malformed or failed validation (such as an empty question, or one over 2,000 characters); `details.errors` names each field. No model call is made. |
| <a id="agl-res-0004"></a>AGL-RES-0004 | 500 | Any other internal failure. |
| <a id="agl-res-0005"></a>AGL-RES-0005 | 200 | Not found: some part of the question cannot be answered from the sources. The response carries the run ID and `missingPart`, and no report. |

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
| <a id="agl-res-0108"></a>AGL-RES-0108 | The final answer broke its rules; the message lists the problems. Sent once per run as the `final_answer` result, so the model can repair it. A second invalid answer ends the run with AGL-RES-0001. |
