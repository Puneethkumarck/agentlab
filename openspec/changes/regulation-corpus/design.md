# Design

## Context

The agent's ADR-0001 decides that the graph is read by code and kept in ordinary Postgres tables; ADR-0003 that a provision is the unit of search. The survey of the file (2026-12-22): 150 articles, 738 numbered paragraphs, about 950 labelled points up to three deep, 35 footnote marks, 8 version markers, and quoted amendments to other laws in Articles 146 and 147.

## Decisions

- **Address.** `mica:36(1)(a)`: the act's key, then the article and the labels below it. It is short, readable for a model, and unique within the corpus. The pinpoint is the same with the act's short name: "MiCA Art. 36(1)(a)". A label is what stands in the brackets; "1." in an unnumbered article is the point `(1)`.
- **Which parts are provisions.** An article, a numbered paragraph, a labelled point. An article without numbered paragraphs has its points directly below it. A dash item, a footnote, a version marker (▼B, or ►C1 … ◄ around a corrected passage) and a quoted amendment (from ‘ to ’, or to the end of its provision: the official text of Article 146 never closes its quote) are no provisions. Dash items and quoted amendments stay in the text of the provision that holds them.
- **Text.** A provision's text is everything it says, its points included, so it can be read and cited alone. Its opening is what stands before its first point, which a later issue shows above a single point. Footnote marks are left out of both. Each paragraph, point and dash item starts on a line of its own.
- **A parser that cannot be sure fails.** Two provisions with one address, an article without a number or title, no article at all, a provision without text, or text that would end up in no provision stop the start. A silently missing article would later look like "not found".
- **Hash.** SHA-256 over the parser's version and the manifest. The manifest holds each file's SHA-256, and every file is checked against it first.
- **Storing once.** One transaction takes a Postgres advisory lock, compares the stored hash, and replaces everything when it differs. A second instance waits for the lock, then finds the hash it wants. Loading runs before the readiness probe turns green.
- **Manifest as JSON**, read with the Jackson that Spring Boot brings.
- **Corpus as files next to the module** (`agents/regulation/corpus`), copied into the image, like the news desk's fixture days. `regulation.corpus.directory` moves it.

## Risks

- EUR-Lex may change its markup. The files are pinned by hash, so this matters only when a person adds a version, and the parser's tests on real files then show it.
- The endpoint counts provisions with one grouped query, so it needs no second table.
