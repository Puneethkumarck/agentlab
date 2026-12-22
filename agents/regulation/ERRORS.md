# Regulation assistant error codes

| Code | HTTP status | Meaning |
| --- | --- | --- |
| <a id="agl-reg-0003"></a>AGL-REG-0003 | 400 | The request was malformed or failed validation, such as search words that are blank, longer than 400 characters or longer than the embedding model reads, or more than 20 `acts`. `details.errors` names the fields. A wrong path, method or content type, or an `Accept` without JSON, carries this code with its own HTTP status (404, 405, 415 or 406). The error itself is always JSON. |
| <a id="agl-reg-0004"></a>AGL-REG-0004 | 500 | Any other internal failure, such as a Postgres that cannot be reached. |
| <a id="agl-reg-0200"></a>AGL-REG-0200 | 400 | A search named an act that is not held. The message lists the acts that are. |

A corpus that cannot be read has no code: the agent does not start, and its log names the file.
