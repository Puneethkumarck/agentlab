# Research agent error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-res-0001"></a>AGL-RES-0001 | 200 | Invalid answer: the model's final answer broke its rules (no answer text, no citation, or a citation to a source not fetched in the run). The response carries the run ID and no report. |
| <a id="agl-res-0002"></a>AGL-RES-0002 | 500 | The model provider failed or could not be reached. |
| <a id="agl-res-0003"></a>AGL-RES-0003 | 400 | The request was malformed or failed validation; `details.errors` names each field. |
| <a id="agl-res-0004"></a>AGL-RES-0004 | 500 | Any other internal failure. |
