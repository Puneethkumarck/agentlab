# A question before the laws are stored is told to try again

The port opens a few seconds before the laws are stored. A question sent in that gap gets 503 with `Retry-After` and `AGL-REG-0203`, for every variant and before any model call. A search and the list of acts get the same reply. One class, `CorpusReadiness`, reads the application's readiness for all three, the same state that the health endpoint shows (owner's decisions, #337 and #339).

This departs from the base standards in two points, for this one reply:

- **It is logged at `INFO`, not `ERROR`.** Nothing is broken and nobody has to act. An error at every start would teach people to ignore errors.
- **Its message says what to do,** not only "Service Unavailable". The rule exists so that no internal detail reaches a caller, and this sentence is fixed and holds none. `AGL-REG-0002`, for an unavailable model, already does the same.

Not chosen: turning the database's "no data" error into a 503, which would hide a corpus that goes missing later; and loading before the port opens, which leaves callers with "connection refused" and the health endpoint silent while the laws load.
