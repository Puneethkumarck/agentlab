# Design

## The eval's player records too

The eval already plays sessions of several turns, moves the clock and checks every step in code. The recorder uses the same scenario format, player and checks, with a recording proxy between the coach and the API. The replay uses them again, with the recorded replies in place of the API. So a recording and its test cannot expect different things.

The scenarios are not those of the eval: they run over the made-up course, so that a change to the real course needs no new recording.

## One coach for all six

A compaction needs older turns. The recorder and the replay start the coach with a limit of 1 token and one turn kept word for word, so the third turn of a session is compacted. Only the compaction scenario has three turns in a session.

## Replies are replayed in order

The coach asks the model one thing at a time within a scenario, so the order is enough and no stage data is needed. The replay also counts the requests: one more or one fewer than recorded fails.

## Not chosen

- **Replacing the replies in every business test.** Those tests need exact replies to provoke what they check, for example a quote that does not occur. The recorded ones prove that the real model's replies have the form that the scripts assume.
