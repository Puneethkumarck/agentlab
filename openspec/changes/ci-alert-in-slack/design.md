# Design

## Decisions

### D1. The script is inside the workflow file
`workflow_run` always takes the workflow from `main`. With the Python script inline (`shell: python`) the job needs no checkout, so it holds the webhook without running any file of the commit that triggered it. The test takes the script out of the YAML file and runs it.

### D2. Data comes from the event file
The script reads the commit title and author from `GITHUB_EVENT_PATH`. No expression puts them into the script or a shell. Slack's markup characters are escaped, so a title cannot mention a channel.

### D3. "Green again" looks at the last verdict before this one
The script asks GitHub for this run's earlier attempts, then for `main`'s earlier runs, and takes the first that ended in success, failure or a timeout. Cancelled and skipped runs are no verdict. It posts only when that verdict was red. A rerun of an older run posts no "green again" when a newer run already has a verdict, since `main`'s state is the newer one's. The job may read Actions and nothing else.

### D4. An alert that cannot be sent fails its own run
Nothing depends on this workflow, so a red `ci-alert` run is the way to see that the webhook is missing or Slack refused. The log holds an HTTP status or an exception's type, never the webhook.

## Risks / Trade-offs

- [When GitHub starts no job at all, as with a billing block, the alert does not start either] → GitHub's own email covers it.
- [It cannot be tried before the merge: `workflow_run` uses `main`'s file] → the tests run the script against a fake GitHub and Slack.
