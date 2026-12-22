# Design

## Context

The file was read before this was written. It has 20 sections and 684 numbered levels: 20 sections, 80 subsections, 201 paragraphs, 221 subparagraphs, 115 clauses, 41 subclauses, 6 items. Each has an `identifier` that agrees with its number and its parent's. Seven more levels stand in quoted amendments and have no identifier. No two addresses differ only in the case of a letter. None of the file's 101 links leads to the act itself, so references inside the act come from the text alone.

## Goals / Non-Goals

**Goals:** the act held whole, US pinpoints, references that are right or reported, answers that compare.

**Non-Goals:** the United States Code or any other US law; margin notes; harder questions built to defeat search (the owner's open decision); runs of the other two variants (#255).

## Decisions

**The format is a field of the manifest, never guessed from the file.** One domain value per format also knows how a pinpoint is written, and is stored with the act, since search builds pinpoints from the act's row. Guessing from the file's name or content would fail silently for a third format.

**Real level names.** `ProvisionKind` gets the US levels. Depth cannot stand in for them: § 2 has paragraphs right below the section, § 4 has subsections there. References name levels, so the reader needs them. The address stays `act:number(label)…`; its first part is the section's number.

**The address is built from the numbers and compared with the file's identifier.** A difference refuses the file.

**Headings are part of the text, margin notes are not.** "In general.—" is enacted text. Margin notes and page marks are the publisher's. A provision is refused when text outside those would be lost.

**Quoted amendments stay text** of the provision that makes them, like in the EU parser.

**A reader of its own.** US references climb by level name ("clause (i)", "paragraph (1)(A)", "subparagraph (A) of paragraph (1)"). The EU reader's grammar would read "paragraph (1)" wrongly. The two share only the target types.

**When does "section 5" mean this act?** Only bare, with "of this Act", or with "of the GENIUS Act". With "of" any other law it is outside. In a provision that amends another law, only references that name a law by name or link are read; the rest are not understood.

**A link and the words before it are one reference.** "Section 3 of the Federal Deposit Insurance Act (12 U.S.C. 1813)" is one reference to that act, place "section 3 (12 U.S.C. 1813)".

**Defined terms come from the file's marks** on provisions marked as definitions. The quoted "security" of § 17 is a term of another law and is left out. Terms that hold only within a section, such as "home State" in § 16(e), are kept: the definition's own text says "In this section".

**Each parser's version is part of the corpus hash.** A later fix to either rebuilds the store.

**XML is parsed as XML** (case kept), without fetching the schema or style sheet it names.

**A wrong target is worse than a missing one.** Every reference of the act that resolves is read once against the text. The rows of MiCA and the directive in the reference report must not change.

**Questions first,** as in #251: questions, key and marks are committed before any search runs on them. No reference leads from EU to US law, so a comparison is marked as deciding only where one side of it needs a second provision.

**One paid run.** New questions first, with the old ones the act could disturb, read by hand; then the whole set. The bar is 80%. Below it the issue goes to the owner.

## Risks / Trade-offs

- Seven levels make small provisions. "Cite the smallest" may cite a clause where the key has the paragraph; the key names the place where the rule stands.
- 684 more provisions compete for 8 results. Old questions can get worse.
- The text is the act as enacted. Later amendments would not show. The README and the notice say so.
- The act takes effect later than its enactment (§ 20). Questions must not claim that a rule already applies.
