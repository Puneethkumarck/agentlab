# Proposal

## Why

MiCA leaves much of the law on e-money tokens to the e-money directive: who may issue, own funds, safeguarding. The assistant holds only MiCA, so it can name the directive but not answer from it. Issue #251 adds the directive as the second act and lets references between the two be followed.

## What Changes

- The consolidated Directive 2009/110/EC of 13 January 2018 joins the corpus with the key `emd`, read by the same parser.
- MiCA's references into the directive lead to its provisions, no longer to an outside act.
- The reference reader learns three forms the directive uses.
- A term defined in both acts gives both definitions.
- At least 4 new eval questions, two of which need both acts. The default variant runs again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-corpus`: the second act.
- `regulation-references`: the new forms, and references between held acts.
- `regulation-evals`: questions about both acts, and which acts a result was measured with.

## Impact

- `agents/regulation`: the corpus folder, the reference reader, eval questions and key, the reports, README and threat model. The context already speaks of acts in general.
- The stored corpus is rebuilt at the next start.
- Paid runs: under $4 a run and $8 in all.
- The other two variants are not run again. Their rows stay from MiCA alone until #255.
