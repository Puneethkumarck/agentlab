# Laws of other countries are held in official English, and published only where their terms allow it

The owner asked for the laws of Japan and the Middle East beside those of the EU and the US. Three things differ from the acts held so far: the law is written in another language, not every publisher lets its text be copied, and one question can now have a different answer in each country.

- **Official English only.** The agent holds the English text that the country's government or regulator publishes. The local embedding model reads English (ADR-0003). Where only the original has legal effect, as in Japan, the list of acts and each answer that cites the act say so.
- **A file is committed only when its terms clearly allow it,** because this repository is public. Any other file stays on the owner's machine, in a folder git and the image build ignore, and only where its terms allow a personal copy. The owner downloads it. The manifest holds its origin and hash, and the agent holds the act only where the file is present and matches. Tests and CI use a made-up act in the same format.
- **An act says what it lacks.** When a translation is older than the law, the manifest names the newer amendments, and an answer that cites the act shows them.
- **Each act has a jurisdiction.** An answer names the jurisdiction of each claim. A question that names none is answered for each jurisdiction whose acts say something about it.
- **Japan comes first,** from its file to a cited answer. The Middle East follows one regulator at a time: Dubai and Abu Dhabi Global Market, whose terms allow a personal copy, then the central banks of the UAE and Bahrain, Turkey and Jordan once the owner has read their terms. The Qatar Financial Centre needs written permission first. A country without such a law is named in the README, and a question about it is not found.
- **New questions decide whether a law is held well.** Twelve for Japan and six for each regulator are written with their expected provisions before any run. The 49 questions held so far must not get worse. Each paid run has a cost limit in its ticket: $15 for Japan, $5 for each regulator.

## What the sources allow (read on 2026-12-24)

| Source | Terms | Plan |
| --- | --- | --- |
| Japan, Payment Services Act, translation of the Ministry of Justice | Public Data License 1.0. Article 13 of Japan's Copyright Act also leaves laws and their official translations unprotected | Commit |
| UAE, Central Bank, Payment Token Services Regulation | Not read: the site refuses programs | Local, unless its terms allow more |
| Dubai, VARA, Virtual Asset Issuance Rulebook | Copies for personal, non-commercial use only | Local |
| Abu Dhabi Global Market, rules on fiat-referenced tokens | Personal use; no distribution without written consent | Local |
| Qatar Financial Centre, Digital Asset Regulations 2024 | No copying without written permission, except a few provisions as part of advice. English is the authoritative language; Article 9 names a stablecoin as an example of an excluded token | Only with written permission: its terms rule out a local copy too |
| Bahrain, Central Bank, Stablecoin Issuance and Offering module | Not read: the site refuses programs | Local, unless its terms allow more |

Jordan and Turkey also have rules on crypto-assets. Jordan's site did not answer, so its texts are unchecked. Turkey's Capital Markets Board publishes the Capital Markets Law in English with the crypto-asset amendments of Law No. 7518 of 2024; the terms for copying it are not stated on the pages read. For Saudi Arabia, Kuwait, Oman, Israel and Egypt the search found no stablecoin law in force, only secondary reports of bans, plans or drafts.

## Considered options

- **The original languages.** The original is the law, and Japan's is current while its translation is not. It needs another embedding model, another word search and answers that translate the law. Rejected for now.
- **Commit every rulebook, since laws are often free of copyright.** Bahrain's copyright law leaves out legislation and official documents, and the UAE's is reported to do the same. Whether that covers a regulator's rulebook, against the terms of its site, is a legal question nobody here can settle. Rejected.
- **Only sources with an open licence.** The simplest, but it leaves the Middle East out. Rejected.

## Consequences

- Each publisher's format needs its own parser and its own reader of references, as ADR-0001 says. Japanese law refers by position ("the preceding paragraph") and has articles such as 62-3.
- The translation of the Payment Services Act stops at Act No. 61 of 2022. The Japanese text has since been amended, among others by Act No. 66 of 2025.
- Orders under an act, such as Japan's Cabinet Office Orders, stay outside acts at first.
- An eval question about an act that is only local can run only where the file is.
