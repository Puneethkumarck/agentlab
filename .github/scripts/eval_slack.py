#!/usr/bin/env python3
"""Post this job's eval results to the Slack channel agentlab-evals.

usage: git diff -U0 --no-color -- agents/research/evals/results.md | eval_slack.py

Only added rows count, so a committed row never passes for this run's result. Reads
SLACK_EVALS_WEBHOOK (secret, never printed), GATED_OUTCOME and RUN_URL from the environment.
Always exits 0: a message that is not sent never changes the job's result.
"""
import json, os, sys, urllib.error, urllib.request

HEADER = "| Model | Loop | Cases | Pass rate | Groundedness | Cost per task (USD) | p95 latency | Run |"
GATED = "framework"
LOOPS = (GATED, "hand-written")


def cells(row):
    return [cell.strip() for cell in row.strip().strip("|").split("|")]


def results(diff):
    """Return the rows the diff adds, by loop."""
    added = (cells(line[1:]) for line in diff.splitlines() if line.startswith("+| "))
    rows = (dict(zip(cells(HEADER), row)) for row in added if len(row) == len(cells(HEADER)))
    return {row["Loop"]: row for row in rows if row["Loop"] in LOOPS}


def verdict(rows, outcome):
    if not rows:
        return "No eval run finished"
    if GATED not in rows:
        return "The gated loop gave no result"
    said = {"success": "The gated loop passed", "failure": "The gated loop failed"}
    return said.get(outcome, "The gated loop was stopped")


def line(loop, rows):
    name = f"{loop} ({'gated' if loop == GATED else 'reported'})"
    if loop not in rows:
        return f"• {name}: did not finish"
    row = rows[loop]
    return (f"• {name}: pass rate {row['Pass rate']}, groundedness {row['Groundedness']}, "
            f"${row['Cost per task (USD)']} per task, p95 {row['p95 latency']}")


def message(diff, outcome, url):
    rows = results(diff)
    lines = [line(loop, rows) for loop in LOOPS] if rows else []
    text = "\n".join([f"Eval on main: {verdict(rows, outcome)}", *lines])
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;") + f"\n{url}"


def post(hook, text):
    """Return what happened, without the webhook or an error's own words, which may hold it."""
    if not hook:
        return "Slack: message not sent, SLACK_EVALS_WEBHOOK is empty"
    if not hook.startswith("https://hooks.slack.com/"):
        return "Slack: message not sent, SLACK_EVALS_WEBHOOK is not a Slack webhook URL"
    try:
        request = urllib.request.Request(hook, json.dumps({"text": text}).encode(),
                                         {"Content-Type": "application/json"})
        urllib.request.urlopen(request, timeout=10).close()
    except urllib.error.HTTPError as e:
        return f"Slack: message not sent, HTTP {e.code}"
    except Exception as e:
        return f"Slack: message not sent, {type(e).__name__}"
    return "Slack: posted to agentlab-evals"


if __name__ == "__main__":
    print(post(os.environ.get("SLACK_EVALS_WEBHOOK", "").strip(),
               message(sys.stdin.read(), os.environ.get("GATED_OUTCOME", ""), os.environ.get("RUN_URL", ""))))
