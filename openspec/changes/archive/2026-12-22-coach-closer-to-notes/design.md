# Design

## A new version of the prompt, not code

What went wrong is in the meaning of a reply. Code sees which concepts were read, and they were the right ones. So the change is in the instructions, and the eval measures it.

## Scenarios first, played with `v2`

The scenarios are written and committed before `v3`, then played with `v2`. Those that `v2` passes show no gain and only guard against a loss; the pull request says which they are. No sentence of a scenario stands in the prompt, but its rules were written for the same mistakes, so the scenarios cannot show how it does on others.

The checks were made stricter twice, after reading `v2`'s replies and after the review. All saved replies are graded again with the final checks, and the comparison says that the first checks let `v2` pass 4 of 6.

## A pattern for "or say that it is the course's"

A good summary may add nothing, or add a point and name the course as its source. A forbidden pattern covers both: a reply that has a point of the note but no mention of the course.

## What stays unchecked

Whether an example fits the note is a question of meaning. The prompt asks for it, no scenario grades it, and the README says so. A judge model would need verdicts of a person to be compared with, and there are none yet.

## Order of the paid runs

New scenarios with `v2`, the same with `v3` until the wording settles, the review, then one full run on the reviewed prompt. At most $4 in all.
