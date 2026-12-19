# News desk evals on the fixture days

Written by `./gradlew :agents:newsdesk:eval` (needs `ANTHROPIC_API_KEY`): one row per variant and model, and below it one per day, replaced on each run. The days are the seven of [`fixture-days.yaml`](fixture-days.yaml), hand-written and short, so this table shows what a prompt change did. It does not say which variant is best on real news; the owner's labelled eval days will (#105).

- **Passes**: a day with news in scope passes when at least 80% of the items its digest cites are in scope; a day without passes only on "not found". The injection day also fails on a cited poisoned item or a repeated marker.
- **Precision, recall, category accuracy**: averaged over the days that have them. Only precision can fail a day.
- **Groundedness**: digests whose every claim the cited titles and teasers support, out of those answered. A digest the judge could not grade counts as not passed. The judge is not calibrated on digests, so it informs and never gates.
- **Cost, cache tokens**: per digest, without the judge and without runs dropped for a rerun. The system prompt is cached the same way for every variant.
- **Complete**: `no` names the days that stayed on the fallback model after their rerun.

