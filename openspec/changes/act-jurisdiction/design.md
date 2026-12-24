# Design: jurisdiction and notice of an act

## Context

`ActDetails` goes from the manifest through the database to the API, and is part of the JSON of a saved answer. The model is told each act by key, name, title and version.

## Decisions

- **The jurisdiction is a name in the manifest** ("European Union"), not an enum. A new one needs no code. The start refuses a missing or blank one.
- **Missing amendments are a list of their own,** beside the notice, and have to be given even when there are none, so nobody forgets them. Code can show and test them.
- **A claim's jurisdictions are worked out from its citations** by the answer, not stored with the claim and not written by the model.
- **The notice of the list of acts is kept** as the acts' notices, each once. A client that reads only this field is told as much as before.
- **Answers saved before are filled in by the migration,** by the format of the cited act, since only EU and US acts existed. Reading them leniently would leave a hole that the page refuses.
- **The model is not told the jurisdiction yet.** That changes the prompt, which is #385, and would void the recordings.
