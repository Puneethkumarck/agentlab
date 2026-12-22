# Regulation assistant error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-reg-0003"></a>AGL-REG-0003 | 404, 405 or 406 | The request was malformed: a wrong path, method or an `Accept` without JSON. The error itself is always JSON. |
| <a id="agl-reg-0004"></a>AGL-REG-0004 | 500 | Any other internal failure, such as a Postgres that cannot be reached. |

A corpus that cannot be read has no code: the agent does not start, and its log names the file.
