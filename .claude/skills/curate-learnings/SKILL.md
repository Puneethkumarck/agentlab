---
name: curate-learnings
description: Shrink docs/agents/learnings.md back under its cap by promoting each entry up the ladder (to a check, then a rule in harness.md, a standard or an ADR), merging duplicates and deleting stale entries. Use when /issue-to-pr says the file is over its cap, when the user says "curate learnings", or on a schedule.
---

`docs/agents/learnings.md` is read by every agent at the start of every issue, so it has to stay short. This skill edits that file (and `harness.md`) on the current branch and leaves the commit to the caller. The caller is either `/issue-to-pr`'s **Curate learnings** run or the user.

Count the entries:

```
awk '/^## Entries/{f=1;next} f&&/^### /{c++} f&&/check pending: #/{p++} END{print c-p}' docs/agents/learnings.md
```

Entries marked `check pending` are not counted: they leave when their check issue closes. The cap is 40, unless the `## Work loop` section of `docs/agents/harness.md` names another. Curate down to the **target**, ten under the cap (30 by default), so that the next few learnings do not trigger another curation at once.

The `## Rules from learnings` section of `harness.md` is curated in the same pass, against its own cap (15 lines by default).

## Steps

1. **Read** the file, `harness.md`, the ADR titles in `docs/adr/`, and the list of checks: the fast-gate tasks, ArchUnit rules and hooks that `harness.md` names.
2. **Sort each entry into one bucket**, checking against the repo rather than the entry's own words:
   - **Stale:** the code, path, command or tool it names has changed so it no longer holds. Grep for it. Delete it.
   - **Already covered:** a check, `harness.md`, a standard or an ADR now says the same thing. Delete it.
   - **Duplicate:** two entries describe one fact. Merge them into the sharper wording and keep the older issue number.
   - **Can be a check:** a mechanical rule could catch the mistake. Unless one is already pending, open an issue for the check (`gh issue create --label ready-for-agent`, with the entry, the proposed check and its failure message in the body, and acceptance criteria: the check fails on the mistake, the fast gate passes, and the learnings entry is deleted). Then mark the entry `check pending: #<n>`. Delete it only once that issue is closed.
   - **A rule, not a check:** it applies to every change but cannot be checked. Sharpen or replace a line under `## Rules from learnings` in `harness.md`, or add one, and delete the entry. A line there that a check, standard or ADR now covers is deleted the same way. If it changes an architectural decision, open a `ready-for-human` issue for an ADR instead and keep the entry until that issue closes.
   - **Keep:** it is true, not covered elsewhere, and cannot go higher. Shorten it to two or three sentences if it is longer.
3. **When still over the target**, rank the kept entries by how recently an issue needed them (the `#<issue>` dates, and grep the last 20 pull request bodies for the entry's key terms). Move the least recent ones to `docs/agents/learnings-archive.md`, which nobody reads by default, until the file is at the target. Entries marked `check pending` are never archived.
4. **Write the summary** for the caller's pull request body: a table of each entry that changed, its bucket, and where it went (deleted, merged into, `harness.md` line, issue `#<n>`, archive).

Done when the counted entries are at or under the target (or every remaining entry is pending a check, which the caller hands off), `## Rules from learnings` is within its cap, every removed entry appears in the summary with its destination, every new check issue exists, and `harness.md` holds each promoted rule.

Never delete an entry only because it is old: age is a reason to verify it, not proof that it is stale.
