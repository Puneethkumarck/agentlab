# Design

## Context

MiCA names articles about 730 times, in some 30 common forms and a tail of rare ones. About a third name another act, often after a list ("Articles 10 to 14 of Regulation (EU) No 1093/2010"). The official file marks up titles and chapters (`tis_III.cpt_3`) but not references: they are plain text. A paragraph's text repeats its points' text.

A wrong relation is a wrong answer in law (agent ADR-0001), so a missing one, reported, is better than a guess.

## Goals / Non-Goals

**Goals:** exact relations that #249 can follow one step at a time; a report that shows what is missing.

**Non-Goals:** a use for the graph in the API; relations the law does not state; "uses term" relations.

## Decisions

- **A loose finder and a strict reader.** The finder marks every stretch of text that may be a reference. The reader must consume the stretch whole or the stretch is not understood. One expression that does both would silently read half of "Articles 22 to 25, 29, 33 Article 34(7)".
- **The act is settled before the provisions.** The reader first looks for the act after the list, then resolves everything in the list in it.
- **Outside references keep the act's number and the place in it.** When #251 adds the e-money directive, its identifier in the manifest makes the same references resolve with no change to the reader.
- **A division is a target of its own.** Resolving "this Title" to each of its articles would put some 20 general mentions among the incoming references of every one of them.
- **"That Regulation" is looked up in the whole numbered paragraph**, in reading order. Article 110a names an act in point (a) and says "that Regulation" in point (b)(iii). A new paragraph starts afresh.
- **References are read from the provisions' own text**, not from the file's markup, so the US act's parser (#252) can reuse what does not depend on EU wording.
- **The reader is in `infrastructure/corpus`** beside the parser; `Reference`, `DefinedTerm` and `Division` are domain types.
- **Text for another law is known by its introduction**, not by its quotation marks: everything after a line such as "is replaced by the following:", with the points below it, and everything in an article titled "Amendment to …". It ends with the provision and not with a closing quote, because the consolidated MiCA has none in Article 144. The cost is a reference reported as not understood.
- **A source the reader does not know makes the whole reference not understood** ("Article 3 of the Staff Regulations"). It is known by the capital letter after "of".
- **Terms are found by their form** ("‘term’ or ‘other form’ means"), not by article number, because another act defines its terms elsewhere.
- **The report is pure parsing**, the same on every machine, so a unit test compares the committed file. The retrieval report could not do that.
- **The 40 are drawn from the text with a pattern of their own and a committed seed**, so a reference the finder does not mark can be among them. They are kept as data with what each should be. They are labelled by a fresh agent that sees the text and not the reader's output. They are not drawn again after a fix.

## Risks / Trade-offs

- A form the finder does not mark is not in the report → a test compares the finder with a plain count of "Article" followed by a number in the same text.
- An agent, not a person, checked the 40 → the report says so.
- References wrongly read among those not picked → the ten hand-picked tests cover the ones the deciding questions need.
