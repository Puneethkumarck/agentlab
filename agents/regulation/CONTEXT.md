# Regulation assistant

Agent 4 answers one question about stablecoin and crypto-asset law from the acts it holds, and points to the exact provisions that say so. It finds them by searching the text and by following the law's own references from one provision to the next.

## Language

### The law

**Act**:
One law the regulation assistant holds, in one dated version, such as MiCA as it stood on 9 January 2024. It has a short name used in every pinpoint.
_Avoid_: document, regulation (one kind of act), source

**Jurisdiction**:
The country, union or financial centre whose law an act is, such as the EU, the US or Japan. Every act has one, and two acts of different jurisdictions can answer the same question differently.
_Avoid_: country (the EU and a financial centre are none), region

**Notice of an act**:
What the text of an act is worth: whether it has legal effect, and where the authentic text is. Every act has its own, and an answer shows the notice of each act it cites. The notice that an answer is not legal advice is another one.
_Avoid_: disclaimer, warning

**Missing amendment**:
A later change of an act that its text here does not hold yet, because the text is older than the law. An answer that cites the act names them.
_Avoid_: outdated act, gap

**Local act**:
An act whose publisher allows only a personal copy, so its file is on the owner's machine and never in the repository. It is held only where the file is; elsewhere the list of acts names it as not present.
_Avoid_: private act, secret act

**Corpus**:
All the acts together, as files kept unchanged from their publisher, with their origin, version date and hash. A few can be missing on a machine, where the publisher's terms do not let the repository hold them. Only a person adds or replaces an act; the agent only reads.
_Avoid_: knowledge base, dataset, library

**Provision**:
One addressable piece of an act: an article, a paragraph or a point of an EU act; a section, subsection, paragraph, subparagraph, clause, subclause or item of a US act; an article, a paragraph, an item or a sub-item of a Japanese act. A provision sits inside the one above it, up to its act. Recitals are not held.
_Avoid_: chunk, passage, node

**Division**:
A numbered part of an act that groups articles: a title, or a chapter of a title; in a Japanese act a chapter, or a section of a chapter. The law refers to divisions as a whole ("this Title"), so a reference can lead to one. It has no text of its own.
_Avoid_: section (a US act's word for an article), group

**Pinpoint**:
The written address of a provision, such as "MiCA Art. 36(1)(a)", "GENIUS Act § 4(a)(1)" or "Payment Services Act Art. 62-3(1)". Code writes it, never the model.
_Avoid_: reference, link, citation (a citation points at a provision; the pinpoint is how it reads)

**Reference**:
A place where the text of one provision names another, by its number or by its position ("the preceding paragraph"), in the same act or another one. It is resolved when the corpus holds the provision or division it names. One the code cannot read whole is not understood: it is reported and leads nowhere.
_Avoid_: edge, link, citation

**Outside act**:
A law, or an order made under one, that a held act refers to but the corpus does not hold. Its name is known, its text is not, so a question that needs its text is not found.
_Avoid_: missing act, external document

**Defined term**:
A word or phrase an act gives a meaning of its own, such as "e-money token", with the provision that defines it. The same term can be defined differently in two acts.
_Avoid_: keyword, entity, glossary entry

### Asking

**Question**:
The one thing a person asks the regulation assistant. Each question is one run, with no memory of earlier ones.
_Avoid_: query (the words of one search), prompt, request

**Search**:
Finding provisions by meaning and by words together, ranked into one list. A question may take several.
_Avoid_: retrieval

**Lookup**:
One use of a tool by the model: a search, reading one provision by its address, following references one step, or looking up a defined term.
_Avoid_: retrieval, fetch

**Part**:
A stretch of a provision too long for one lookup, cut only between its paragraphs and points, never inside a sentence. The model can cite a provision only once it has every part of it.
_Avoid_: chunk, page, section

**Answer**:
What the provisions say about the question, each claim with a citation, with the jurisdictions the claim is about, together with the version date and the notice of every act it cites and the notice that it is not legal advice. It says what the law requires and never whether someone complies.
_Avoid_: advice, opinion, report (agent 1's word)

**Claim**:
One statement of an answer, in the model's words, with at least one citation.
_Avoid_: finding, sentence

**Citation**:
A pointer from a claim to a provision whose full text the model was given in the same run, by reading it, or shown whole as the result of a search, a followed reference or a looked-up term, or given whole with the question. A provision seen shortened, or only named, cannot be cited.
_Avoid_: footnote, source, reference

**Not found**:
The run outcome when the corpus cannot answer any part of the question. It names that part, and the outside act when one is why.
_Avoid_: I don't know, partial answer

**Variant**:
One of the ways the regulation assistant can answer, compared on the same questions: one search and one model call; several searches that the model chooses; searches plus following references and defined terms, which is the default; or the same as the default on another engine, which saves its runs.
_Avoid_: mode, strategy, pipeline

**Saved run**:
A run kept step by step, so that it can go on after it stopped, or be looked at once it has ended. Only one variant saves its runs, and only for a limited time.
_Avoid_: thread, session, conversation (each question is still a run of its own)

**Branch**:
A new run that starts from one step of a saved run, either as it was or with something changed, such as what a lookup returned. The saved run stays as it was.
_Avoid_: replay (looking at a saved run, without a new one), fork, retry
