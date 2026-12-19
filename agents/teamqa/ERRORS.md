# Team Slack agent error codes

The agent has no API of its own, so these codes appear in its log, not in a response.

| Code | Meaning |
| --- | --- |
| <a id="agl-tmq-0004"></a>AGL-TMQ-0004 | Any other failure while working on a mention. The message may be left without a reply. |
| <a id="agl-tmq-0200"></a>AGL-TMQ-0200 | Not connected to Slack: opening the connection failed, for example `invalid_auth` for a wrong app-level token. The agent tries again after `application.slack.retry-delay` (10 s) for as long as it runs. |
| <a id="agl-tmq-0201"></a>AGL-TMQ-0201 | Slack refused to add or remove the ⏳, or did not answer. The reply is posted all the same; a ⏳ that could not be removed stays. |
| <a id="agl-tmq-0202"></a>AGL-TMQ-0202 | Slack refused the reply, or did not answer. The message keeps its ⏳ and has no reply. |
