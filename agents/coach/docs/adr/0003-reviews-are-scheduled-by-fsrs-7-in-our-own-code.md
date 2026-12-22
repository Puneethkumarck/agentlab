# Reviews are scheduled by FSRS-7, in our own code

The plan named SM-2, an algorithm from 1987 that knows no probability of recall. FSRS predicts that probability and asks again when it has fallen to a wanted level, here 90%. Its version 7 came out with `fsrs-rs` 7.0.0 on 2026-11-10 and is the default there. We use its default parameters, since a new learner has no reviews to fit any to. In the project's public benchmark (read on 2026-12-22, log loss, lower is better), the defaults score 0.340 when reviews within a day count, where FSRS-6 fitted to each person scores 0.384. When only reviews on later days count, the fitted FSRS-6 is ahead, 0.346 to 0.362. A learner here often answers twice on one day, and only FSRS-7 is made for that. In the first table a plain moving average does better than the defaults (0.330), but it does not depend on the time that passed, so it cannot say when to ask.

There is no FSRS-7 for the JVM. `java-fsrs` 1.0.0 is FSRS-6, from July 2025. So the formulas are ported into the domain: plain functions of the state, the rating and the elapsed time, with the clock passed in. Tests compare them with values produced by `fsrs-rs` 7.0.0, and the generator is kept beside them. The project's BSD 3-Clause notice goes with the port.

The scheduler decides **when** to ask a question again. A second, simpler model decides **what** to learn next: Bayesian knowledge tracing gives each concept a mastery from its reviews, and a concept is ready when all it needs first is mastered.

The model never rates an answer. It says for each key point whether the answer makes it, with the words that do; code checks those words and derives the rating: all key points is good, all but one is hard, anything less is again, and a hint caps the rating at hard. The fourth rating of FSRS, easy, is never given.

## Considered options

- **SM-2.** A page of code, but it predicts no probability, so there is nothing to check it against. Rejected.
- **`java-fsrs`.** An older algorithm, with random intervals by default and Jackson 2 at run time. Rejected.
- **Calling `fsrs-rs` through native code.** A Rust build for 200 lines of arithmetic. Rejected.
- **Parameters fitted per learner.** Needs hundreds of reviews. A backlog issue.

## Consequences

- An update of the algorithm means porting again and making new reference values.
- Reviews are kept whole, so the state of every question can be computed again after a change.
- The parameters of the knowledge tracing are common values, not fitted ones, so mastery orders concepts; it is no measured probability.
