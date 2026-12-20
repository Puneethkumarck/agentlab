# Team Slack agent error codes

The agent has no API of its own, so these codes appear in its log, not in a response.

| Code | Meaning |
| --- | --- |
| <a id="agl-rpd-0001"></a>AGL-RPD-0001 | Invalid answer: after its one repair (AGL-RPD-0108) the answer still broke its rules, or there still was none. |
| <a id="agl-rpd-0002"></a>AGL-RPD-0002 | No model is available: the primary model and the fallback model both failed after their retries. |
| <a id="agl-rpd-0004"></a>AGL-RPD-0004 | Any other failure while working on an event, such as a model request refused with a 4xx (a missing `ANTHROPIC_API_KEY`). A failed run gets a reply that says something went wrong; another failure may leave the message without one. |
| <a id="agl-rpd-0005"></a>AGL-RPD-0005 | Not found: the sources do not hold the answer. The reply names what is missing. |
| <a id="agl-rpd-0006"></a>AGL-RPD-0006 | Step limit: the run took `repodesk.run.max-steps` steps (16) without an answer, although the model was told to finish before that. |
| <a id="agl-rpd-0007"></a>AGL-RPD-0007 | Budget exhausted: the run used `repodesk.run.token-budget` tokens (800,000). |
| <a id="agl-rpd-0008"></a>AGL-RPD-0008 | Timeout: the run reached `repodesk.run.timeout` (120 s), checked between model calls. |
| <a id="agl-rpd-0009"></a>AGL-RPD-0009 | Stagnated: two steps in a row asked for the same tool calls. |
| <a id="agl-rpd-0010"></a>AGL-RPD-0010 | Guard tripped: the question or the answer held an injection marker, personal data or a secret, or a guard failed. The audit log names the guard. |
| <a id="agl-rpd-0011"></a>AGL-RPD-0011 | Model refused: the model declined the question. The run is not repeated on the fallback model. |
| <a id="agl-rpd-0200"></a>AGL-RPD-0200 | Not connected to Slack: Slack refused to open a connection (for example `invalid_auth` for a wrong app-level token), or the socket failed or stayed silent for `application.slack.open-timeout` (10 s). The agent tries again after `application.slack.retry-delay` (10 s) for as long as it runs. |
| <a id="agl-rpd-0201"></a>AGL-RPD-0201 | Slack refused a call; the log names the method and the reason. When it refused the reply (for example `is_archived`), the message keeps its ⏳ and has no reply. When it refused to show the thread (for example `missing_scope`), the reply asks for a new message. |
| <a id="agl-rpd-0202"></a>AGL-RPD-0202 | Slack did not answer a call, answered with a server error or limited the rate, also after two more tries. For the reply, the message keeps its ⏳ and has no reply; for the thread, the reply asks for a new message. |
| <a id="agl-rpd-0203"></a>AGL-RPD-0203 | GitHub could not be read and the run has no answer: it was away, gave an unusable answer, rejected `GITHUB_READ_TOKEN` or limited the rate. The line holds the run's ID and outcome, and the reply says that GitHub could not be read. |
| <a id="agl-rpd-0204"></a>AGL-RPD-0204 | Not screened: TypeSafe could not be reached, was too slow or answered 408, 429 or 5xx, also after two more tries, refused the request (for example 401 for a wrong `TYPESAFE_API_KEY`), or gave no known option. The line holds the ID of the screening. The message gets no reaction and no reply; the writer can mention the agent. |
| <a id="agl-rpd-0205"></a>AGL-RPD-0205 | Postgres did not save a message, the acceptance of an offer, or a 👍 or 👎. The event is not acknowledged, so Slack sends it again. When an offer itself cannot be saved, there is no 👀, and the next start screens the message again. After the acknowledgement it can mean that a mention got no notice about the daily cap; the next start takes it up. At the pick-up after a start, the code means that a message stays unfinished until the next start. |

Reaching the daily cap is no failure and has no code. It is one warning, `Daily cap reached`, with the day and the amount, and then one line for each question that was not answered.

Codes 0001 to 0011 and 0203 belong to one run and are logged with its ID. The thread gets one fixed reply for the cause: ask a smaller question (0006 to 0009), ask in other words (0001, 0011), ask without the secret or instruction (0010), or ask again later (0002, 0203). For 0005 it names what was not found, and for 0203 what is missing when the model said so.

No line holds text of a question, a thread, a source or an answer. Look it up in the run's history by its ID.

For a message without a mention, 0201 and 0202 can also mean that its thread or the agent's own ID could not be read. Then it is not screened and nothing appears in the channel. When Slack refuses the 👀 of an offer, 0201 is logged and there is no offer. When it does not answer, 0202 is logged and the offer stays, since the 👀 may be there.

When Postgres goes away after a message was acknowledged, the work goes on, and each status that was not saved is logged without a code, and so is spending that was not saved. The next start looks in the thread for the reply, and screens a message again whose `IGNORED` was not saved.

A ⏳ Slack refuses to add or remove is logged as a warning without a code, since the reply is posted all the same.

## Tool error results

These codes go to the model as a tool's result, `{"error":{"code","message","fix"}}`, and the run goes on.

| Code | Meaning |
| --- | --- |
| AGL-RPD-0101 | An argument is invalid: an empty query, a page below 1, a path with a `..` segment, a method that is not offered, a workflow that is not a file name or ID, a job that was not listed in the run, or arguments that do not fit the schema. |
| AGL-RPD-0102 | Nothing on `main` at that path (the message names similar paths when GitHub gives some), or no such issue, pull request, workflow or CI run. |
| AGL-RPD-0103 | GitHub's MCP server cannot be reached after two more tries, or GitHub itself answered it with a server error. |
| AGL-RPD-0104 | GitHub refused the call: a query it cannot read, or a `GITHUB_READ_TOKEN` that is missing, wrong (`401 Bad credentials`) or lacks a permission (`403`). |
| AGL-RPD-0105 | GitHub's MCP server answered with something unusable. |
| AGL-RPD-0106 | The model called a tool this agent does not offer. |
| AGL-RPD-0107 | Any other tool failure; the message hides its detail. |
| AGL-RPD-0108 | The final answer broke its rules, could not be read, or was missing; the message says which. Sent once per run. |
| AGL-RPD-0109 | The call named another repository, another ref or a commit and never reached GitHub, or the issue it asked for has moved to another repository. |
| AGL-RPD-0110 | GitHub limits the rate of calls, most often of code searches (10 a minute). The message names the time to wait when GitHub gives one. |
