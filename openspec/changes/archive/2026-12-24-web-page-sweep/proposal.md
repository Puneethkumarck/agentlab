# Proposal: the page for a keyboard, a small screen and little motion

## Why

Each view was checked when it was built, but not all three together (spec #355, stories 32 to 36): from opening the page to reading an answer without a mouse, on a phone, enlarged, and without animation.

## What Changes

- The focus gets a clear outline of the page's own in light and dark.
- Nothing scrolls sideways or is cut off at 320 pixels, also with the longest provision of the real acts.
- With reduced motion set, nothing on the page can move.
- An answer, and an ending without one, get headings, so a screen reader can jump to them.
- The browser tests can start an agent that holds the real acts.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: a requirement for use without a mouse, on small screens and with reduced motion.

## Impact

- **Code:** the page's styles and headings, and the tests' launcher. The agent does not change.
