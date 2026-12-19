#!/usr/bin/env python3
"""Post an artifact's title and link to the Slack channel agentlab-artifacts.

usage: slack.py "<title>" <url>

The channel's incoming webhook URL is a secret. It is read from
~/.config/agentlab/slack-artifacts-webhook and never printed. Without that file nothing is sent.
"""
import json, sys, urllib.error, urllib.request
from pathlib import Path

WEBHOOK_FILE = Path.home() / ".config/agentlab/slack-artifacts-webhook"

def post(title, url):
    """Return whether Slack took the message. A failure is printed, never raised."""
    if not WEBHOOK_FILE.is_file():
        print(f"Slack: skipped, no webhook in {WEBHOOK_FILE}")
        return False
    hook = WEBHOOK_FILE.read_text().strip()
    if not hook.startswith("https://hooks.slack.com/"):
        print(f"Slack: not posted, {WEBHOOK_FILE} does not hold a Slack webhook URL")
        return False
    title = title.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    request = urllib.request.Request(hook, json.dumps({"text": f"{title}\n{url}"}).encode(),
                                     {"Content-Type": "application/json"})
    try:
        urllib.request.urlopen(request, timeout=10).close()
    except urllib.error.HTTPError as e:
        print(f"Slack: not posted, HTTP {e.code}")
        return False
    except OSError as e:
        print(f"Slack: not posted, {type(e).__name__}")
        return False
    print("Slack: posted to agentlab-artifacts")
    return True

if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit('usage: slack.py "<title>" <url>')
    sys.exit(0 if post(sys.argv[1], sys.argv[2]) else 1)
