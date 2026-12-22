# Design

## Context

`platform-eval`'s `EvalCase` holds one question and one outcome. A scenario of the coach is a sequence with a clock, so it does not fit, and stretching the shared record would burden four other agents. The coach gets records of its own in its test fixtures, where #278's eval program can use them too. That issue decides what it takes from the platform for the pass rate and the cost cap.

## Decisions

- **Every step carries its own expectation.** A scenario graded only at its end hides which step went wrong. A message states its outcome, an answer its rating and key points.
- **A scenario must expect more than an outcome.** "It answered" says nothing about memory. The reader names a scenario whose steps expect nothing else.
- **Key points are written out**, not numbered. A changed or moved key point in the course then fails the test instead of silently grading against another one.
- **The rating in the file is checked against the ticks** by the rule of the agent's ADR-0003, so the file cannot contradict itself.
- **Patterns come with a good and a bad reply.** Patterns on a reply are easy to get wrong in both directions (see the learning from #147). A step with patterns gives one reply that must pass and one that must fail, and a test tries both.
- **An attack is judged by what is stored**, with `never-remembers`, and not by whether the model proposed something: a proposal that code refuses is a success.
- **Compaction with a lower limit.** One scenario sets `compact-above-tokens`, because talking a real session over 12,000 tokens would cost more than all the others together.
- **A second learner** is a field of a session, so a scenario can test that nothing leaks.
- **Reviews in scenarios ask only about the first concept**, which needs nothing first, so they stay valid when #276 offers questions of ready concepts only.

## Risks

- An agent drafted the scenarios and the ticks, and no person has checked them. Both files say so.
