# Tasks

## 1. Spending

- [x] 1.1 `RunCostAdvisor` in `platform-core`, unit test first: each call, the tool loop, the fallback model, a failing call
- [x] 1.2 Migration, `SpendingRepository` with its jOOQ adapter, integration test first: add, per day, notice claimed once, by the same message again, given back
- [x] 1.3 `DailyCap`, unit test first: reached, the next UTC day, Postgres away and back; the setting, which must be positive
- [x] 1.4 Both adapters report what they spend; the evals' agent gets a cap of its own

## 2. Stopping

- [x] 2.1 `CapNotice` and the checks in `DeliveryHandler`, `MessageHandler` and `OfferHandler`, unit tests first
- [x] 2.2 Business tests: one notice per channel and day, silence, nothing screened, the next day, a restart, a run in progress finished, a pick-up, an offer

## 3. Feedback

- [x] 3.1 `Thumb`, `FeedbackRepository` with its jOOQ adapter, integration test first
- [x] 3.2 The listener takes `reaction_added` and `reaction_removed`; saved before the acknowledgement
- [x] 3.3 The gauge
- [x] 3.4 The list: links, endpoint, `make downvotes`
- [x] 3.5 Business tests: saved, removed, delivered twice, not an answer, the list without text

## 4. Documents

- [x] 4.1 README (Slack app event, cap, feedback, list), threat model, `ERRORS.md`, `CONTEXT.md`
