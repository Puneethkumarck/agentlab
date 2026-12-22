# Proposal

## Why

The assistant holds only EU law. People who issue or use stablecoins ask how the US rules compare. Issue #252 adds the GENIUS Act (Public Law 119-27) beside MiCA and the e-money directive, so one question can be answered from both sides with citations to each.

## What Changes

- The act joins the corpus with the key `genius`, as the official USLM XML from govinfo, with a parser of its own.
- The manifest names each act's format. The format picks the parser, the reference reader and the way a pinpoint is written.
- US pinpoints read "GENIUS Act § 4(a)(1)".
- References are read from the text and from the file's own links. Every other law is an outside act.
- The act's definitions become defined terms.
- The notice of `GET /v1/acts` also says what the US text is.
- At least 6 new eval questions, 3 of them comparing EU and US law. The default variant runs again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-corpus`: a second format, the levels of a US act, and the third act.
- `regulation-references`: references and terms of a US act.
- `regulation-answers`: pinpoints as each law writes them.
- `regulation-evals`: questions about US law and comparisons.

## Impact

- `agents/regulation`: corpus folder, parser, reference reader, a migration (format of an act, new kinds of provision), eval questions and key, the reports, README, threat model, context.
- **BREAKING** for a corpus folder of someone's own: each act in its manifest needs a `format`.
- The stored corpus is rebuilt at the next start.
- Paid runs: under $4 a run and $8 in all. The other two variants run again in #255.
