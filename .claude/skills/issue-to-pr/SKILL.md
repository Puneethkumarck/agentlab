---
name: issue-to-pr
description: Take one ready-for-agent GitHub issue from pick to merged pull request - OpenSpec propose and apply, one review round by fresh agents, fixes, learnings, pull request, merge after a passing full gate. Use when the user says "work the next issue", "work loop", or runs `/loop /issue-to-pr`.
---

One run takes **one issue** from pick to merge, then ends. `/loop /issue-to-pr` repeats it until no issue is eligible.

The project facts this skill needs live in the `## Work loop` section of `docs/agents/harness.md`: the model the run and its reviewers use, the fast and full gate commands, how CI reports on `main` and on pull requests, and where the run log goes. Read it before step 1. When the session runs on another model than the one it names, report that and end the run.

All state is in GitHub and the change folder: the assignee, the pushed branch, the pull request, the ticks in `tasks.md`, the `Review round done` comment. The gate's result is in a file on this machine (step 7). Every commit is pushed (`git push -u origin <branch>`), so the work is visible to whoever picks it up. A run that finds work in progress **resumes** at the first step whose completion criterion is not yet met.

**Checks.** One issue has **one** heavy run: the full gate, started in step 7 on the branch's last commit. It is the gate of step 8. Before it, run no full gate, coverage or mutation task.

- While you work, run the narrowest check that covers the change: compile, and the unit test class you are writing. Run the fast gate once when a step ends (step 3, and step 4 after its last fix), not after each task.
- Integration and business tests start containers and a Spring context before the first test. Write a task group's integration tests first, then run them in one call naming each class; after a failure, rerun only the classes that failed. Name only classes you wrote or changed: the gate runs the rest.
- One Gradle build at a time in a checkout. Run any command that may take more than a few minutes in the background and wait for its completion notice.

**Run log.** When a step starts, run `.claude/skills/issue-to-pr/step-log.sh <n> <step>` with the step's name: `pick` (once the issue number is known), `propose`, `apply`, `review`, `learnings`, `archive`, `gate` (step 7) or `merge` (once the gate has exited 0). A run that resumes an issue marks `resume` first, then the step it resumes at. When work on an issue stops (the run ends or hands off), run it with `stop`, then record the run as **Record the run** says.

## Steps

### 1. Pick

Require `git status --porcelain --untracked-files=no` to print nothing; on a dirty tree, report what is uncommitted and end the run.

Then read the CI result of `main`'s head commit, as `harness.md` says. No result yet, or a run still in progress, is not waited for: go on. A finished run that failed means `main` is red, and this run deals with that instead of picking an issue:

- A red-main issue is already open (`gh issue list --state open --search "main is red in:title"`): when it is labelled `ready-for-human`, report that `main` is red and waits for a human, end the run, and in a loop stop the loop. Otherwise resume it on its `fix/<n>-*` branch as **Fix a red main** says.
- Read the failed log. When the cause is not in the code (a container that did not start, a cancelled run, a test `learnings.md` names as flaky) and it is the first attempt, rerun the failed jobs and go on to pick.
- Otherwise `gh issue create --title "main is red: <run>" --label ready-for-agent --label bug`, with the other fields `harness.md` lists, with the failing lines and the commit in its body, assign it to this account, `git switch -c fix/<n>-main-red origin/main`, and follow **Fix a red main**. That is this run's pull request.

Then count the learnings, leaving out entries marked `check pending`: `awk '/^## Entries/{f=1;next} f&&/^### /{c++} f&&/check pending: #/{p++} END{print c-p}' docs/agents/learnings.md`. When the count is over the cap (40, or what `harness.md` names), this run curates instead of picking an issue. A curate issue that is already open (`gh issue list --state open --search "Curate learnings in:title"`) is resumed on its `chore/<n>-*` branch. Otherwise `gh issue create --title "Curate learnings: <count> entries, cap <cap>" --label ready-for-agent`, with the other fields `harness.md` lists, assign it to this account, `git switch -c chore/<n>-curate-learnings origin/main`, and follow **Curate learnings**.

Otherwise run `.claude/skills/issue-to-pr/next-issue.sh`.

- `none`: report that nothing is eligible and end. In a loop, stop the loop.
- `pick <n>`: `gh issue edit <n> --add-assignee @me`, fill the issue's missing fields (`harness.md`, Issue and pull request fields), set its project Status to `In Progress`, `git fetch origin` and `git switch -c feat/<n>-<change-name> origin/main`. `<change-name>` is the kebab-case name the OpenSpec change will carry.
- `resume <n>`: `git fetch origin`, switch to its `feat/<n>-*` branch and resume. When no such branch exists, create it as for `pick`.

Done when `main`'s head did not fail (or fixing it is this run's work), the learnings are within their cap (or curating them is this run's work), the issue is assigned to this account, and its branch is checked out with a clean tree.

### 2. Propose

Read the issue with its comments (`docs/agents/issue-tracker.md`), its parent spec, `CONTEXT.md`, `docs/agents/learnings.md`, and every ADR and engineering standard that covers the area (`harness.md` lists the standards). Then run the `openspec-propose` skill for the issue. `tasks.md` holds no task that runs the full gate, a whole test suite or a coverage or mutation gate: step 7 does that.

The proposal follows the ADRs. When the issue needs a decision no ADR settles, or its text contradicts an ADR, **hand off** (below) with the question; architecture is the user's to decide.

Done when `openspec validate <change-name>` passes, every acceptance criterion in the issue is covered by a scenario in the change's specs, and the change is committed.

### 3. Apply

Run the `openspec-apply-change` skill, each task test-first at the seams the parent spec agreed.

Done when every task in `tasks.md` is ticked, the tests you wrote pass, the fast gate exits 0, and the work is committed. Go straight to step 4: the reviewers do not wait for a check.

### 4. Review with fresh agents

Spawn two fresh agents in one message, each on the review model `harness.md` names. Each brief holds only what is listed here, so the review is of the code and not of your account of it:

- **Spec review**: the diff command `git diff origin/main...HEAD`, the issue number, and the change folder `openspec/changes/<change-name>`. Report requirements that are missing or partial, behaviour nobody asked for, and requirements implemented wrongly, each with the spec line and `file:line`.
- **Code review**: the same diff command, `docs/agents/harness.md`, `docs/adr/`, `CONTEXT.md` and the standards listed in `harness.md`. Report correctness bugs, each with the input that triggers it, and breaches of a standard or ADR, each citing the rule and `file:line`. Leave out what the full gate already enforces.

There is one review round. Fix every finding, test-first where it is behaviour, or record under `## Review findings not fixed` (for the pull request body) why it is wrong. When a finding you accept as real cannot be fixed, **hand off**. Run the tests of each fix, then the fast gate once after the last one, and commit; the fixes are not reviewed again. Then comment on the issue `Review round done: <x> fixed, <y> not fixed`, so a resumed run does not review again.

Done when every finding of the round is fixed or recorded as wrong, the fast gate exits 0 on the committed tree, and the issue carries the `Review round done` comment.

### 5. Record learnings

Look back over the run: what cost a failed check, a review finding, a gate failure or a wrong turn, and what you would want to know at the start of the next issue. Most runs add nothing; record only what the code, an ADR and `harness.md` do not already say. Put each lasting learning as high up the ladder in `docs/agents/learnings.md` as it will go:

1. **A check** that fails when the mistake is made. When it is small and lives in the build (a lint rule, an ArchUnit rule, a test), add it in this branch with a test that shows it failing on the mistake, then run that test and the fast gate, which must pass on the existing code. Otherwise, and always for a hook, anything under `.claude/` or a CI file, open a `ready-for-agent` issue for it, with the fields `harness.md` lists (acceptance criteria: the check fails on the mistake, the fast gate passes, and the learnings entry is deleted) and add the learning as an entry marked `check pending: #<issue>`.
2. **A rule** under `## Rules from learnings` in `harness.md`, when it applies to every change but cannot be checked. Sharpen or replace an existing line there before adding one; that section is capped too (15 lines, or what `harness.md` names). An architectural decision goes to a `ready-for-human` issue for an ADR instead.
3. **An entry** in `learnings.md`, in that file's form, saying why it cannot be a check. Sharpen or delete existing entries rather than adding duplicates.

When a learning is a defect or limitation in a third-party library, SDK or API, also write an **upstream report** as `docs/upstream/README.md` says, and name it in the learning's entry or rule.

Done when each learning is a check in this branch that passes the fast gate, a `harness.md` line, or an entry (with an issue for any pending check), each library defect has its upstream report, and all of it is committed. Over the cap is fine here: the next run curates.

### 6. Archive

Run the `openspec-archive-change` skill so `openspec/specs/` carries the change's requirements for the next proposal, and commit. The archive folder `openspec/changes/archive/` is committed, so the commit holds the updated `openspec/specs/` and the move of `openspec/changes/<change-name>` to `openspec/changes/archive/<date>-<change-name>`.

Done when `openspec/changes/<change-name>` is gone from the committed tree and `openspec validate --all` passes.

### 7. Start the gate and open the pull request

Steps 5 and 6 added the branch's last commits, so start the gate now, with nothing uncommitted, as a background command that writes its commit and exit code to the gate file (`<full gate>` is the command `harness.md` names):

```
sha=$(git rev-parse HEAD); <full gate> > <log> 2>&1; echo "$sha $?" > "$(git rev-parse --path-format=absolute --git-common-dir)/issue-to-pr/<n>.gate"
```

While it runs, do the rest of this step, which needs no build, and make no commit.

`gh pr create` against `main`, with every field `harness.md` lists under Issue and pull request fields: `--assignee @me`, `--label <type>`, `--milestone "<the issue's milestone>"` and `--project AgentLab`, then set the pull request's project Status to `In Progress`. Check with `gh pr view <pr> --json assignees,labels,milestone,projectItems` that none is empty. The body starts with `Closes #<n>`, since the issues it blocks are released only when it closes. It then lists each acceptance criterion with the test that proves it, and any `## Review findings not fixed`. Then run `/pr-artifact <pr>` (`.claude/skills/pr-artifact/`) to attach the Assessment and the Code Tour to the pull request's head commit. Skip it only when `harness.md` sets the pull request summary to none. Pull request artifacts are a preview API: when publishing fails for a reason the notes cannot fix (a 403 or 404 from the artifacts endpoint, a missing Python package), add `Artifacts not published: <error>` to the pull request body and go on; it never blocks the merge. When a later commit changes behaviour, run it again, so the artifacts describe the commit that merges; each run saves a new version.

Done when the gate was started on the branch's last commit, the pull request is open with every field `harness.md` lists set, its body starts with `Closes #<n>`, its head is the branch's last commit, and its Artifacts tab holds an Assessment and a Code Tour, or its body says why they were not published (or `harness.md` sets the summary to none).

### 8. Merge

1. **The gate**: the gate file reads `<sha> 0`, where `<sha>` is the pull request's head commit, and nothing is uncommitted. When the file is missing or names another commit, run the gate again; builds it already passed come from the cache. When it holds another exit code, fix the cause, run the failing test class alone, commit, push, run `/pr-artifact` again when the fix changes behaviour, and run the gate again. A failure in a build the branch does not change gets one more gate run before it is treated as real. After two failed gates on your own code, **hand off**.
2. **Pull request checks**: only when `harness.md` says step 8 waits for pull request checks, wait for them in the background (`gh pr checks <pr> --watch`) and treat a failure as a failed gate. Otherwise the local gate decides the merge.
3. `git fetch origin`. When `git merge-base --is-ancestor origin/main HEAD` fails, `main` has moved: merge `origin/main` into the branch, push, and run the gate again, so the tree that merges is the tree that passed.
4. `gh pr merge <pr> --squash --match-head-commit <sha> --delete-branch`, so the issue lands on `main` as one commit.
5. Set the project Status of the issue and the pull request to `Done`, in case the project's own workflows have not.
6. `git switch main` and `git pull --ff-only` (not in a worktree whose `main` is checked out elsewhere). The run ends here: step 1 of the next run reads the result of `main`'s CI.

Done when the pull request is merged, the issue is closed, both show `Done` in the project, the run is recorded, and `main` is checked out and up to date with `origin/main`.

## Fix a red main

A red `main` gets a small pull request of its own, with no OpenSpec change, so steps 2 and 6 do not apply. Its step marks are `pick`, `apply`, `review`, `learnings`, `gate` and `merge`.

1. Where the failure is behaviour, write the failing test first; fix; run that test and the fast gate; commit.
2. One code review as in step 4, briefed with the diff command and the failed run's log. There is no spec review.
3. Steps 5, 7 and 8. The pull request body starts with `Closes #<n>`, the red-main issue, and names the failed run.

When the fix needs a decision, the issue is relabelled `ready-for-human`, and later runs stop at step 1 until a human merges it.

## Curate learnings

A learnings file over its cap gets a small pull request of its own, with no OpenSpec change, so steps 2, 5 and 6 do not apply. Its step marks are `pick`, `apply`, `review`, `gate` and `merge`.

1. Run `/curate-learnings` (`.claude/skills/curate-learnings/`), then commit.
2. One review as in step 4 by one fresh agent, briefed with the diff command and `docs/agents/learnings.md`. It reports any deleted entry whose fact still holds and is not covered by a check, a `harness.md` line or an open issue. Fix or answer each finding.
3. Steps 7 and 8. The pull request body starts with `Closes #<n>` and holds the skill's summary table.

When `/curate-learnings` cannot bring the count down to the cap (most entries are waiting on checks that are not built), merge what it did, then **hand off** with the list of pending check issues, so the next run does not curate again.

## Record the run

`.claude/skills/issue-to-pr/step-log.sh <n> report` prints the minutes per step and in total. Record them where `harness.md` says, as one row per issue and day:

```json
{"issue": 33, "title": "<issue title>", "date": "<yyyy-mm-dd>", "outcome": "merged | handed-off",
 "steps": {"pick": 0, "…": 0}, "total": 0, "heavyBuilds": 1, "reviewFindings": 0, "gateFailures": 0, "learnings": {"checks": 0, "rules": 0, "entries": 0},
 "notes": "<what cost time, in a sentence, or empty>"}
```

`heavyBuilds` is the number of times the run started the full gate; `reviewFindings` is the step-4 total, fixed or not; `gateFailures` is the number of gate runs that ended non-zero, a tally the run keeps itself because each gate run overwrites the gate file; `learnings` counts what step 5 added at each rung. These are how you tell whether learnings work: over many issues, review findings and gate failures per issue should fall, and more learnings should land as checks than as entries. The row holds numbers and one sentence: no code, names of people or secrets. When `harness.md` names no run log, put the JSON in the final message.

## Hand off

When a step says to hand off: add anything the run learned to `docs/agents/learnings.md` (step 5), comment on the issue with what blocks it and what a human must decide or do, `gh issue edit <n> --add-label ready-for-human --remove-label ready-for-agent --remove-assignee @me`, set its project Status back to `Todo`, commit and push any work in progress to the branch, leave the branch and any pull request open, `git switch main`, and record the run. The run ends there; the next run picks another issue.
