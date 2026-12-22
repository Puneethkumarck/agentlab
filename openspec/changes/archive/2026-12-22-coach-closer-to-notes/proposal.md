# Study coach: replies that stay closer to the notes

## Why

In two live sessions on 2026-12-22, 2 of 27 teaching replies held a mistake, and one of them passed on an article's mistake as true. The coach also mixed the course into the summary of an article, answered more than was asked, and softened what a note says (#281).

## What Changes

- System prompt `v3`: an article can be wrong, and the note decides; what the course adds to an article is named as the course's; a reply answers the question and stops; a rule of a note keeps its strength; an example must fit the note.
- Six new eval scenarios, committed before the prompt and played with `v2` first.
- The full eval with `v3`, its results, and the comparison in the README.

## Capabilities

### Modified Capabilities

- `coach-sessions`: what a reply does with material that disagrees with the course, and how much it answers.
- `coach-evals`: the scenarios cover it.

## Impact

`agents/coach` only: a prompt file, its version in `application.yml`, the eval scenarios and results, one test and the README. The course's notes do not change. The replayed recordings are matched by order, so they still pass; the README asks for new ones after a prompt change, and the owner decides about that.
