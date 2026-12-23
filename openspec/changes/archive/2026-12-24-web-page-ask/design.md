# Design: ask a question on the page

## Decisions

- **One click is one question.** Asking is a mutation. A lock that is set in the click itself refuses a second one: the library reports "pending" only a moment later. The button stays focusable and is marked as disabled, so a person on the keyboard does not lose their place.
- **Only `AGL-REG-0203` is sent again without a click,** by a wait of the page's own. The agent refuses it before any model call. The library's retry pauses in a hidden tab, so a return to the tab would send a question that costs money.
- **The states of asking are one union:** ready, waiting for the laws, working, answered, ended, failed. The agent refuses at once, so while the page waits, a new try counts as working only after a second. Otherwise a screen reader would hear "working" on every try.
- **The time passed is a timer of its own,** outside the live region, so a screen reader does not read every second. It starts with the try that runs, not with the click.
- **An answer stays until the next question is sent,** also when a blank question is refused: it was paid for. The question it belongs to stands above it, because the box can be changed meanwhile.
- **Every failure says that the question may still have cost money.** The page cannot know: a model may have been asked before the connection was lost, before both models failed, or before a reply the page cannot read.
- **Nothing is kept.** No storage, no address, `autocomplete="off"` so that the browser does not restore the box.
- **What the search and the question share** moves to `shared`: the choice of acts, the check of the words, an act's version and origin.
- **Each browser test scripts the model for its own question.** Every model call holds the question, so stubs match on it and tests can run side by side. A test with a failing model starts an agent of its own, because failures open that agent's circuit breaker. Each of these questions holds a mark. That a free call asks no model is shown by the model having met no call without the mark.

## Risks / Trade-offs

- A run that ends after the page was closed cannot be shown again. Saved runs are out of scope (ADR-0004).
