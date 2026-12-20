## Decisions

- **Files, loaded by Grafana's own provisioning.** The image reads `/otel-lgtm/grafana/conf/provisioning`. Our provider file and alert file are mounted beside the image's files, so its three dashboards stay.
- **Objectives are metrics.** `agentlab.objective.success` and `agentlab.objective.p95` are settings of the platform that each agent can override. The dashboard and the alerts read the two gauges, so a change is made in one place.
- **Percentiles come from buckets of the observations**, `agentlab.run`, `agentlab.screening`, `gen_ai.client.operation` and `spring.ai.tool`. Percentiles computed in the agent cannot be combined over time. Tokens, steps and cost keep their sums and counts only, to keep the number of series small.
- **The first event of a counter counts.** A counter is created at its first event, so its first sample is 1 and `increase` shows 0. Prometheus gets `created-timestamp-zero-ingestion`, which writes a zero at the counter's start time. The alternative, registering every label value at zero, needs a list per agent.
- **Counts are exact.** Plain `increase` guesses at the edges of its window: over a day the bars showed 8 of 11 runs, and 2 events could count as 3. `increase(x[5m] anchored)` takes the last sample before the window and guesses nothing. It is a feature that Prometheus calls experimental, so a new version of the image needs a look at the dashboard. A test refuses a plain `increase`.
- **A final answer that was sent back is quality, not a tool error**, on the dashboard and in the alert. The counter itself is as before.
- **A made-up tool name is recorded as `unknown`.** The platform knows it by its error code, `AGL-<agent>-0106`. The span keeps the real name in its own name.
- **Spending is read from Postgres**, like the thumbs, and not from `DailyCap`, whose check writes and logs. While Postgres cannot be written, the gauge is too low; the log then holds errors, which have an alert.
- **The Slack connection gauge exists only with tokens**, so an agent that is not meant to be connected raises no alert. It shows the result of the last check and opens no connection itself.
- **The wait for an answer** runs from the time Slack gave the message to the posted reply. Accepted offers are left out: their wait includes the time until somebody says yes. A message without a mention that the agent was answering when it stopped is left out too, since its record does not say whether it was an offer.
- **No log lines on the dashboard.** The agents' application logs are not sent to Loki; only the payload records are, and those hold text of messages. The dashboard counts warnings and errors instead and links to the traces.
- **An alert without data is OK**, since most agents do not have every metric.

## Risks

- The gate checks the files, the mounts and the names of the metrics. That Grafana loads them is checked by hand on a throwaway container.
- With a handful of runs a day a share of failures jumps. The alerts on success and p95 time need five runs in their window, the one on cost three, and the one on tools two errors.
