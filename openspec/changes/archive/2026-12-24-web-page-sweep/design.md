# Design: the page for a keyboard, a small screen and little motion

## Decisions

- **400 % zoom is tested as a window of 320 by 256 pixels.** That is what a window of 1280 by 1024 becomes at 400 % (WCAG 2.2, 1.4.10).
- **The longest provision comes from an agent with the real acts.** It starts in about 20 seconds without any model. Copying the text into a test would go stale. An integration test of the agent names the longest one a search can find; `genius:4` as a whole is longer, but no search returns it. The layout does not depend on the colours, so this test runs in light only.
- **A long word matters more than a long text.** One more test fills every view with a word wider than the screen.
- **Reduced motion is one rule for the whole page.** The page has no animation today, so a test sets one on an element and expects it not to run.
- **An answer stands under a heading of its own.** The question is no heading: it can be 2,000 characters long.
