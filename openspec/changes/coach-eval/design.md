# Design

## A player of its own

The platform's `EvalRunner` asks one question per case and checks the cost after each. A scenario has up to seven turns, several sessions and four kinds of model runs, so the coach has its own player. It reuses the platform's recording model (tokens, calls and cost of every request, whichever run makes it) and its Markdown table.

## Playing and grading are apart

The player saves what each step showed: the reply as the API gave it, all memories of the learner, the mastered concepts, whether a summary stood in for older turns, and what the step cost. The grader reads only the saved files and the scenario file. A mistake in a check therefore costs nothing to correct. A saved scenario keeps its messages, and a run is not graded against other messages.

## One coach for each compaction limit

`compact-above-tokens` is read when the coach starts, so the player starts one coach for each value the scenarios name. Within a coach, each scenario has learners of its own, and memories, sessions and reviews belong to a learner. The clock goes back to the start before each scenario.

## What is measured where

The recorder is read and emptied after every step, so a step's cost holds all its runs: the turn, its summary and its memory check. Closing a session is a step too, because it writes the episode. Time is taken around the request, since the coach's clock stands still.

## Error or failure

A reply with a run outcome is what the coach did, so a timeout or a tripped guard fails the step. A reply without one (the provider is down, the coach answers 5xx) says nothing about the coach's quality. The scenario then ends as an error, stays open, and its cost still counts.

## Marks against ticks

Most questions of the graded answers wait for other concepts, so a new learner cannot be asked them. The eval gives these answers to the marker itself. It reports how many key points were marked as ticked, and how many answers got a better rating than their ticks allow, because that error makes a learner stop too early.

## Not chosen

- **A judge.** Every check of these scenarios can be made by code (AG-E4).
- **Running at night.** The harness's nightly run is agent 1's. The task is local only, as the issue says.
