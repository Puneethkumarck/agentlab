## Why

The assistant holds Japan's Payment Services Act, but not what its provisions refer to or how it defines its terms, so following a reference or looking up a term finds nothing there (#384). The act points by position ("the preceding paragraph", "the following Article") hundreds of times, which no reader of ours understands.

## What Changes

- A reader for Japanese acts in English finds references by number and by position, lists and ranges, and resolves them in the act's own order.
- Articles of other laws, and orders under the act, are named as outside the corpus.
- Replacement wording (quoted, or in a table's later columns) is reported as not understood: it is another provision's text and must not be read from where it is quoted.
- Defined terms come from the act's "The term … as used in … means".
- The report of references gets the act's counts, what was not understood, and a check of 40 mentions of its own.

The references of the EU and US acts do not change. No prompt, no API field and no paid call.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-references`: references and defined terms of a Japanese act in English; a check of forty for it.

## Impact

`agents/regulation`: the reader of Japanese acts (its version goes up, so the corpus is stored again at the next start), the reference report and its check, README. No migration.
