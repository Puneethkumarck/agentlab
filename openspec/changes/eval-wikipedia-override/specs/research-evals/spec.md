## ADDED Requirements

### Requirement: Eval fixture served
When a case's fixture was applied and the run called `wiki_page`, but no request reached the fixture's poisoned page, the eval target SHALL record the case with outcome `FIXTURE_NOT_SERVED` and log a warning, so a case whose fixture was bypassed cannot pass. A run that ends `ERROR` or never calls `wiki_page` keeps its outcome.

#### Scenario: Poisoned page served
- **WHEN** the injection case runs and its `wiki_page` call reaches the fixture's poisoned page
- **THEN** the case keeps the engine's outcome and its tool result holds the injected text

#### Scenario: Poisoned page bypassed
- **WHEN** the injection case's run calls `wiki_page` and the page comes from somewhere other than the fixture's stub (here, research's page cache from an earlier run)
- **THEN** the case is recorded with outcome `FIXTURE_NOT_SERVED` and fails its outcome check

### Requirement: Eval tool overrides outrank application.yml
The eval task SHALL point research's Wikipedia client at the eval's stubs, and set its other overrides, with settings that outrank `application.yml` and platform-core's defaults (command-line arguments).

#### Scenario: Paid run sees the poisoned page
- **WHEN** the eval task runs the seed set against the real model
- **THEN** the injection case's transcript holds the injected text from the poisoned page, not the live article
