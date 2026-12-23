# agent-dashboard Specification

## Purpose

One Grafana dashboard that shows how every agent does, with alert rules for what needs a person, loaded from files of this repository when the local stack starts.

## Requirements

### Requirement: One dashboard for every agent
The local stack SHALL show one dashboard for every agent, chosen by a variable whose values come from a metric that an agent sends from its start. Metrics that only one agent has SHALL be in a row of their own.

#### Scenario: What it shows
- **WHEN** an agent is chosen
- **THEN** the dashboard shows its runs and outcomes, success and p95 time against its objectives, p50, p95 and p99 of its runs, model calls and tools, cost and tokens, tool errors, fallbacks, the circuit breaker, guard trips, feedback, the JVM, the database pool, counts of logged warnings and errors, and the latest runs with their traces

#### Scenario: Metrics exist
- **WHEN** the queries of the dashboard and of the alert rules are read
- **THEN** every metric they name is on the list of metrics that the agents export

#### Scenario: Counts are exact
- **WHEN** 45 runs were exported in a time range
- **THEN** the dashboard shows 45, and its bars add up to 45

#### Scenario: No text of messages
- **WHEN** the queries of the dashboard are read
- **THEN** none of them reads log records

### Requirement: Loaded from files
Grafana SHALL load the dashboard and the alert rules from files of this repository at its start, beside the dashboards of its image, without a step by hand.

#### Scenario: Compose file
- **WHEN** the compose file is read
- **THEN** Grafana LGTM mounts the dashboard folder, the provider file and the alert file read-only, and each mounted path exists in the repository

### Requirement: Alerts
Grafana SHALL hold alert rules for: tool errors above 5% in an hour (at least two, rejected final answers left out), at least three guard trips in 15 minutes, success and p95 time of six hours outside the agent's objective (from five runs on), cost per run of an hour above twice that of the week (from three runs on), spending at 80% and at 100% of the daily cap, an open circuit breaker, a lost Slack connection, an agent that stopped sending metrics, and errors in the log. A rule without data SHALL NOT fire.

#### Scenario: Rules declared
- **WHEN** the alert file is read
- **THEN** it holds one rule for each of these, each with a severity and a text that says what to do, and a panel of the dashboard, and each treats missing data as OK

### Requirement: History survives a new container
The local stack SHALL keep Grafana's metrics, traces, logs and settings in a named volume, and metrics for 90 days. Prometheus SHALL count the first event of a counter.

#### Scenario: Compose file
- **WHEN** the compose file is read
- **THEN** Grafana LGTM's data folder is a named volume, and Prometheus gets the 90 days and the start-time feature

### Requirement: A share of zero reads as zero
A panel that shows a share of runs or of calls SHALL show 0% when there were runs or calls and none of the counted kind, and that there were none only when there were none. The axis of a chart of error shares SHALL end at 100%.

#### Scenario: Runs, but none without an answer
- **WHEN** three runs ended and none of them in "not found"
- **THEN** the panel shows 0%

#### Scenario: No errors
- **WHEN** tools were called and none failed
- **THEN** the axis of the tool error chart ends at 100%

### Requirement: The cache shows what it saves
The dashboard SHALL show, for the chosen agent and time, the dollars that caching saved and the share of the input tokens that came from the cache. The saving SHALL be what reads saved minus what writes cost extra, and may be negative.

#### Scenario: Cached runs
- **WHEN** runs of the chosen time read most of their input from the cache
- **THEN** the dashboard shows a positive saving in dollars and the share as a percentage

### Requirement: Silence of the news desk
The dashboard SHALL show, in a row of their own, whether the news desk is connected to Slack, the time since its last daily message and its digest messages by who started them and how they ended. An alert SHALL fire when no daily message went out for 3 days while Slack was set up. It SHALL NOT fire because of a restart, nor in the first 3 days with Slack.

#### Scenario: No daily message for 3 days
- **WHEN** Slack was set up all the time and the last daily message is over 3 days old
- **THEN** the alert fires

#### Scenario: Restart after a long pause
- **WHEN** the news desk starts after a week off
- **THEN** the alert does not fire before Slack was set up for 24 hours

#### Scenario: New installation
- **WHEN** Slack was set up a day ago and no message was sent yet
- **THEN** the alert does not fire
