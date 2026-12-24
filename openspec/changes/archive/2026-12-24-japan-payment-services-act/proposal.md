# Proposal: Japan's Payment Services Act is held

## Why

A question about Japan is not found today. The Payment Services Act is Japan's law on stablecoins, which it calls electronic payment instruments (spec #381, ADR-0007).

## What Changes

- The default corpus holds the act, from the Word file of the Ministry of Justice's translation site, with its warnings.
- A third format of act: a Japanese act in English. Its reader takes the levels from the paragraph styles and the numbers from the text, and refuses a file whose levels and numbers disagree or whose text would be lost.
- A table stays whole in the provision it stands in.
- Own words too long for the embedding model, such as a table, are searched in pieces. Before, they stopped the start.
- The README says which laws are held, what of Japan's act is not, and for which countries no law was found.

References and defined terms of the act follow in #384, the questions in #386.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-corpus`: the new format and the act.
- `regulation-search`: how long own words are searched.

## Impact

- **Database:** the format is allowed, and a provision has a list of embeddings in place of one. The corpus is stored anew at the next start.
- **Existing questions:** Japan's provisions compete in every search without a limit to acts. The free retrieval report shows the effect, and #387 measures the answers.
