## Context

The EU reader resolves "paragraph 1 of this Article", the US reader climbs by level names. Japan's act writes each place from the article down ("Article 40, paragraph (1), item (ii)") and points by position. ADR-0001: code reads the law's own structure. ADR-0007: each publisher's format has its own reader of references.

## Goals / Non-Goals

**Goals:** no wrong link; everything named is either resolved, named as outside, or reported.
**Non-Goals:** holding orders; the scope of a term; terms coined in passing ("hereinafter referred to as").

## Decisions

- **A small grammar, then a resolver.** The grammar turns a provision's words into groups: members joined by commas, "and", "or" and "through", each with article, paragraph, item and sub-item, and an owner behind it ("of the preceding Article", "of that Article", "of the Banking Act"). The resolver turns members into addresses. One long pattern for all was rejected: owners stand behind lists that hold brackets.
- **Order comes from the act, not from arithmetic.** The article after 62-2 is 62-3, and a range holds what the act has between its ends.
- **A law behind a list owns the whole list,** also across brackets, and what is excluded in such a bracket. "Article 2, paragraph (28) … of the Banking Act" must not lead to our Article 2(28), which exists.
- **"That" takes the last one named before it in the same provision,** with its law. When that one is a range, or there is none, it is not understood.
- **A bare item or paragraph directly behind "excluding" or "limited to"** belongs to the place in front of the bracket. Any other bare one is read from where it stands.
- **Table rows:** the first column names provisions, of the law whose provisions the paragraph says the table is about, else of this act. Later columns are replacement wording.
- **Slips stay slips.** "Article 2, paragraph (xviii)" is reported, not repaired. "Article 940, (1)" is read: a number in brackets behind an article can only be its paragraph.
- **The forty are drawn and labelled before the reader exists,** by a rule for this act's wording, because the rule for EU acts knows neither "item" nor "preceding". The rule for MiCA is not touched.

## Risks / Trade-offs

- "That paragraph" may mean one further back → all are read through once by hand, and the forty include some.
- About 270 mentions of orders → `follow_references` names each only once per provision, as it does today.
