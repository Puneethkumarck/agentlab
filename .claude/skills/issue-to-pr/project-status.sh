#!/usr/bin/env bash
# usage: project-status.sh <issue-or-pr-url> <status>
# Adds the item to the project harness.md names (idempotent) and sets its Status.
set -euo pipefail
url=$1 status=$2
owner=${PROJECT_OWNER:-Puneethkumarck} number=${PROJECT_NUMBER:-2}
project=$(gh project view "$number" --owner "$owner" --format json -q .id)
read -r field option < <(gh project field-list "$number" --owner "$owner" --format json \
  | jq -r --arg s "$status" '.fields[] | select(.name=="Status") | "\(.id) \(.options[] | select(.name==$s) | .id)"') || true
[ -n "${option:-}" ] || { echo "no Status option named '$status'" >&2; exit 1; }
item=$(gh project item-add "$number" --owner "$owner" --url "$url" --format json -q .id)
gh project item-edit --id "$item" --project-id "$project" --field-id "$field" --single-select-option-id "$option" >/dev/null
echo "$url -> $status"
