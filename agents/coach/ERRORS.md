# Study coach error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-coa-0003"></a>AGL-COA-0003 | 404, 405 or 406 | The request was malformed: a wrong path, method or an `Accept` without JSON. The error itself is always JSON. |
| <a id="agl-coa-0004"></a>AGL-COA-0004 | 500 | Any other internal failure. |
| <a id="agl-coa-0200"></a>AGL-COA-0200 | 404 | The course has no concept with this ID. `GET /v1/concepts` lists them. |

A course that cannot be read, or that contradicts itself, has no code: the agent does not start, and its log says why.
