# Laws of other countries are held in their publisher's English, and committed only where its terms allow it

The owner asked for the laws of Japan and the Middle East beside those of the EU and the US. Three things differ from the acts held so far: the law is written in another language, not every publisher lets its text be copied, and one question can now have a different answer in each country.

- **English only, from the government or regulator.** The local embedding model reads English (ADR-0003). Such a text is not always the law itself: Japan's ministry calls its translations reference material, and only the Japanese original has legal effect. The list of acts and each answer that cites such an act say so.
- **A file is committed only when its terms clearly allow it,** because this repository is public. Any other file stays on the owner's machine, in a folder git and the image build ignore, and only where its terms allow a personal copy. The owner downloads it. The manifest holds its origin and hash, and the agent holds the act only where the file is present and matches. Tests and CI use a made-up act in the same format.
- **No committed file quotes an act that is only local.** The reports under `evals`, the pictures and the recordings quote provisions, so they are made from committed acts only, and a test fails when one names a local act. Eval results for a local act stay on the owner's machine; only their numbers are committed.
- **An act says what it lacks.** When a translation is older than the law, the manifest names the newer amendments, and an answer that cites the act shows them.
- **Each act has a jurisdiction,** and an answer names the one each claim is about. The `acts` field of a question limits it, and code enforces that. Without the field, a question that names a jurisdiction is answered for that one, and a question that names none for each jurisdiction whose acts say something about it.
- **Japan comes first,** from its file to a cited answer. The Middle East follows one regulator at a time: Dubai and Abu Dhabi Global Market, whose terms allow a personal copy, then the central banks of the UAE and Bahrain, Turkey and Jordan once the owner has read their terms. The Qatar Financial Centre needs written permission first. A country without such a law is named in the README, and a question about it is not found.
- **New questions decide whether a law is held well.** Twelve for Japan and six for each regulator are written with their expected provisions before any run. The 49 questions held so far must not get worse. Each paid run has a cost limit in its ticket: $15 for Japan, $5 for each regulator.

## What the sources allow (read on 2026-12-24)

| Source | Terms | Plan |
| --- | --- | --- |
| Japan, Payment Services Act, translation of the Ministry of Justice | Public Data License 1.0. Article 13 of Japan's Copyright Act also leaves laws and their official translations unprotected | Commit |
| UAE, Central Bank, Payment Token Services Regulation | Not read: the site refuses programs | Undecided until the owner has read the terms |
| Dubai, VARA, Virtual Asset Issuance Rulebook | Copies for personal, non-commercial use only | Local |
| Abu Dhabi Global Market, rules on fiat-referenced tokens | Personal use; no distribution without written consent | Local |
| Qatar Financial Centre, Digital Asset Regulations 2024 | No copying without written permission, except a few provisions as part of advice. English is the authoritative language; Article 9 names a stablecoin as an example of an excluded token | Only with written permission: its terms rule out a local copy too |
| Bahrain, Central Bank, Stablecoin Issuance and Offering module | Not read: the site refuses programs | Undecided until the owner has read the terms |

Jordan and Turkey also have rules on crypto-assets. Jordan's site did not answer, so its texts are unchecked. Turkey's Capital Markets Board publishes the Capital Markets Law in English with the crypto-asset amendments of Law No. 7518 of 2024; the terms for copying it are not stated on the pages read. For Saudi Arabia, Kuwait, Oman, Israel and Egypt the search found no stablecoin law in force, only secondary reports of bans, plans or drafts.

## Considered options

- **The original languages.** The original is the law, and Japan's is current while its translation is not. It needs another embedding model, another word search and answers that translate the law. Rejected for now.
- **Commit every rulebook, since laws are often free of copyright.** Bahrain's copyright law leaves out legislation and official documents, and the UAE's is reported to do the same. Whether that covers a regulator's rulebook, against the terms of its site, is a legal question nobody here can settle. Rejected.
- **Only sources with an open licence.** The simplest, but it leaves the Middle East out. Rejected.

## Consequences

- Each publisher's format needs its own parser and its own reader of references, as ADR-0001 says. Japanese law refers by position ("the preceding paragraph") and has articles such as 62-3.
- The translation of the Payment Services Act stops at Act No. 61 of 2022. The Japanese text of 2026-12-24 lists five later amendments: Acts No. 68 and No. 97 of 2022, No. 79 of 2023, No. 66 of 2025 and No. 64 of 2026.
- Supplementary provisions are left out, like the recitals of an EU act. Each amendment brings its own and their article numbers start again at 1, so they would clash with the act's. They hold start dates and transitional rules, so a question about those is not found.
- Twelve of the 49 questions name no jurisdiction. With Japan held they may be answered for it too, which costs tokens: one question already comes close to the limit of a run. The first paid run checks this.
- Orders under an act, such as Japan's Cabinet Office Orders, stay outside acts at first.
- An eval question about an act that is only local can run only where the file is.
