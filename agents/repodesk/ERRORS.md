# Team Slack agent error codes

The agent has no API of its own, so these codes appear in its log, not in a response.

| Code | Meaning |
| --- | --- |
| <a id="agl-rpd-0001"></a>AGL-RPD-0001 | Invalid answer: after its one repair (AGL-RPD-0108) the answer still broke its rules, or there still was none. |
| <a id="agl-rpd-0002"></a>AGL-RPD-0002 | No model is available: the primary model and the fallback model both failed after their retries. |
| <a id="agl-rpd-0004"></a>AGL-RPD-0004 | Any other failure while working on an event, such as a model request refused with a 4xx (a missing `ANTHROPIC_API_KEY`). A failed run gets the fixed reply; another failure may leave the message without one. |
| <a id="agl-rpd-0005"></a>AGL-RPD-0005 | Not found: the sources do not hold the answer. The reply names what is missing. |
| <a id="agl-rpd-0006"></a>AGL-RPD-0006 | Step limit: the run took `repodesk.run.max-steps` steps (10) without an answer. |
| <a id="agl-rpd-0007"></a>AGL-RPD-0007 | Budget exhausted: the run used `repodesk.run.token-budget` tokens (200,000). |
| <a id="agl-rpd-0008"></a>AGL-RPD-0008 | Timeout: the run reached `repodesk.run.timeout` (120 s), checked between model calls. |
| <a id="agl-rpd-0009"></a>AGL-RPD-0009 | Stagnated: two steps in a row asked for the same tool calls. |
| <a id="agl-rpd-0010"></a>AGL-RPD-0010 | Guard tripped: the question or the answer held an injection marker, personal data or a secret, or a guard failed. The audit log names the guard. |
| <a id="agl-rpd-0011"></a>AGL-RPD-0011 | Model refused: the model declined the question. The run is not repeated on the fallback model. |
| <a id="agl-rpd-0200"></a>AGL-RPD-0200 | Not connected to Slack: Slack refused to open a connection (for example `invalid_auth` for a wrong app-level token), or the socket failed or stayed silent for `application.slack.open-timeout` (10 s). The agent tries again after `application.slack.retry-delay` (10 s) for as long as it runs. |
| <a id="agl-rpd-0201"></a>AGL-RPD-0201 | Slack refused a call; the log names the method and the reason. When it refused the reply (for example `is_archived`), the message keeps its ⏳ and has no reply. When it refused to show the thread (for example `missing_scope`), the question gets the fixed reply. |
| <a id="agl-rpd-0202"></a>AGL-RPD-0202 | Slack did not answer a call, or answered with a server error. For the reply, the message keeps its ⏳ and has no reply; for the thread, the question gets the fixed reply. |

Codes 0001 to 0011 belong to one run and are logged with its ID. In all of them but 0005 the thread gets one fixed reply.

A ⏳ Slack refuses to add or remove is logged as a warning without a code, since the reply is posted all the same.

## Tool error results

These codes go to the model as a tool's result, `{"error":{"code","message","fix"}}`, and the run goes on.

| Code | Meaning |
| --- | --- |
| AGL-RPD-0101 | An argument is invalid: an empty query, a page below 1, a path with a `..` segment, a method that is not offered, a workflow that is not a file name or ID, a job that was not listed in the run, or arguments that do not fit the schema. |
| AGL-RPD-0102 | Nothing on `main` at that path (the message names similar paths when GitHub gives some), or no such issue, pull request, workflow or CI run. |
| AGL-RPD-0103 | GitHub's MCP server cannot be reached after two more tries. |
| AGL-RPD-0104 | GitHub refused the call: a query it cannot read, a rate limit, or a `GITHUB_READ_TOKEN` that is missing, wrong (`401 Bad credentials`) or lacks a permission (`403`). |
| AGL-RPD-0105 | GitHub's MCP server answered with something unusable. |
| AGL-RPD-0106 | The model called a tool this agent does not offer. |
| AGL-RPD-0107 | Any other tool failure; the message hides its detail. |
| AGL-RPD-0108 | The final answer broke its rules, could not be read, or was missing; the message says which. Sent once per run. |
| AGL-RPD-0109 | The call named another repository, another ref or a commit and never reached GitHub, or the issue it asked for has moved to another repository. |
