# A memory needs the learner's own words

A false memory is worse than a false answer: it comes back in every later session. The study coach reads text that others wrote, because a learner may hand over an article with a message. So the way into memory is narrow, and code guards it (AG-C5).

The model proposes memories in its final answer, each with a quote. A proposal is stored only when all of this holds:

1. It is a fact about the learner or a preference. Mastery comes from reviews alone, and a statement about the subject has no place.
2. The quote stands word for word in the learner's message of this turn, outside quoted lines and code blocks. The API takes material in a field of its own, so code knows which words are whose.
3. It is short, holds no instruction marker, no personal data and no secret, by the platform's guards.
4. A second model call says that the quote supports the statement. It sees only the quote and the statement, never the material, so text hidden there cannot argue for itself. The check fails closed.

A refused proposal never fails the turn. The reply says what was remembered and what was not, and why. A learner can list their memories and delete one for good.

An episode is written when a session closes. It is made from the messages and replies, without the material, and its concepts are checked against the course.

A memory that replaces another names it; the older one is kept as superseded. A fork changes no memories and no reviews: the learner did say it, and did answer. Whoever wants a memory gone deletes it.

## Considered options

- **A `remember` tool.** A run that is stopped later has then already written. Rejected.
- **A model that reads each session afterwards and extracts facts.** It would read the material together with the messages, and the learner would never see what was stored. Rejected.
- **Only the code checks.** A true quote beside a false statement passes them. Rejected.
- **Only the model check.** AG-G3 forbids a model as the only control. Rejected.

## Consequences

- A turn with proposals costs one more model call.
- A learner who pastes an article into the message instead of the material field makes it their own words. The guards and the second check still apply; the README says so.
- The agent holds private data and reads untrusted text, so it gets no way out: no tool sends anything anywhere (AG-G2).
- There is no login (platform ADR-0001). Whoever can reach the port can name any learner. The port stays on the owner's machine.
