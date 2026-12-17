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

### The base standards' Feign-era rules still apply to agents: walk their checklists before apply

#4, 2026-12-17. Code review raised 9 findings from base-standard rules the first draft skipped, because their text is written for Feign and payment services: MapStruct at every layer boundary (tool arguments, tool results and API responses too), one `@RestControllerAdvice` returning `ApiError`, the client rules on a `RestClient` adapter (2 s connect and 5 s read timeouts, `@Retryable` on 5xx or timeout, typed exceptions in `domain.exceptions`, `application.clients.<name>.url`), and AG-H6's ban on pass-through domain services. Before writing production code, go through the checklist at the end of `docs/agents/standards/coding-standards.md` and the agent standards' "Base standard area" table. A `@Retryable` adapter is proxied, so its test injects the port, not the class. Not a check because these rules cover design choices (whether a mapper or a service is warranted) that ArchUnit cannot see; exception placement and private constructors are now checked by `AgentArchitectureRules`.

### MapStruct-generated null guards count against the 70% branch-coverage gate

#4, 2026-12-17. JaCoCo measures the generated `*MapperImpl` classes, and every mapper method adds `if (x == null)` branches that tests rarely reach. On #4, 24 of 29 missed branches were in three generated mappers, and the full gate failed at 0.66. Before step 7, run `./gradlew :<module>:coverageReport` once the mappers exist and read the per-class branch counts in `build/reports/jacoco/coverageReport/coverageReport.xml`. Not a check because whether generated code counts toward coverage is a decision for a human (#4 hand-off).
