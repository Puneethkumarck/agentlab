# Learnings

Things an agent discovered while working an issue, which the next agent would otherwise have to discover again. `/issue-to-pr` reads this file before proposing a change and adds to it in step 5. `/curate-learnings` keeps it short.

## What belongs here

A fact that is true of this repo and not obvious from the code, the ADRs, `CONTEXT.md`, `docs/agents/harness.md` or the standards. For example: a check that fails for a reason its message does not give, a tool that behaves differently here than its docs say, a step that costs a review round when skipped.

Leave out what happened on one issue (that is in the pull request), and what the code or a doc already says.

## The ladder: a learning goes as high as it can

1. **A check.** A lint rule, ArchUnit rule, hook, test or build task that fails when the mistake is made. It never needs remembering again. This is the best home.
2. **A rule.** A line under `## Rules from learnings` in `docs/agents/harness.md` (capped at 15 lines), a standard, or an ADR, when the learning is a rule for every change but cannot be checked mechanically.
3. **An entry here.** Only when it is neither. Each entry says why it cannot be a check.

A learning that can become a check, but whose check is not built yet, stays here with `check pending: #<issue>`. That issue's last acceptance criterion deletes the entry. Pending entries do not count against the cap.

## The cap

At most **40 entries** (`harness.md` may set another number). Every agent reads this whole file at the start of every issue, and each extra rule lowers the odds that all of them are followed. When an addition takes the file over the cap, the next `/issue-to-pr` run curates it down to 30 before picking an issue.

## How to add one

- One entry per learning, newest at the bottom, in this form:

  ```markdown
  ### <the learning in one line>

  #<issue>, <YYYY-MM-DD>. <What happens, and what to do about it. Two or three sentences, with file paths or commands.> Not a check because <reason>.
  ```

- When a learning is already here, sharpen that entry rather than adding a second one.
- When an entry turns out to be wrong or no longer true, delete it.

## Entries
