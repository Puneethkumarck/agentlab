# Team Slack agent error codes

The agent has no API of its own, so these codes appear in its log, not in a response.

| Code | Meaning |
| --- | --- |
| <a id="agl-tmq-0004"></a>AGL-TMQ-0004 | Any other failure while working on an event. The message may be left without a reply. |
| <a id="agl-tmq-0200"></a>AGL-TMQ-0200 | Not connected to Slack: Slack refused to open a connection (for example `invalid_auth` for a wrong app-level token), or the socket failed or stayed silent for `application.slack.open-timeout` (10 s). The agent tries again after `application.slack.retry-delay` (10 s) for as long as it runs. |
| <a id="agl-tmq-0201"></a>AGL-TMQ-0201 | Slack refused the reply; the log names the reason, for example `is_archived`. The message keeps its ⏳ and has no reply. |
| <a id="agl-tmq-0202"></a>AGL-TMQ-0202 | Slack did not answer, or answered with a server error, when the reply was posted. The message keeps its ⏳ and has no reply. |

A ⏳ Slack refuses to add or remove is logged as a warning without a code, since the reply is posted all the same.
