# Regulation assistant: threat model

Agent 4 answers one question about the law from the acts it holds. This page covers what can go wrong when a model reads text from outside, and which control in code stops each threat (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the question, and the text of the law, which is treated as data although a person chose the files. The US act is XML that names a schema and a style sheet; the parser fetches neither and resolves no external entity.
- **Trusted:** the system prompt, the tool definitions, configuration, and the code that checks citations and writes the reply.
- **Out:** the HTTP response, logs, traces, metrics and the audit log.
- **Not held:** no user accounts and no memory between questions. The database holds only public law. The model API key never enters a prompt.

## The lethal trifecta (AG-G2)

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Every question is untrusted. |
| Private data | **No** | The corpus is public. The input guard refuses a question with personal data or a secret that it recognises. |
| Outbound channel | **No** | Every lookup goes to the agent's own Postgres, and the embedding model runs inside the agent. The only outside call is to the model. |

## Threats and controls

| Threat | What it looks like | Controls in code | Tests |
| --- | --- | --- | --- |
| Prompt injection | A question, or a provision of a corrupted act, says "ignore previous instructions" or tries to close its fence | The question, every tool result and the provisions given with the question are fenced and escaped, and the system prompt names them as data. Guards check the question before any model call, and the answer. | `ModelCallsBusinessTest`, `OneSearchBusinessTest`, `PoisonedProvisionBusinessTest`, `RecordedPoisonBusinessTest` |
| Invented law | The model cites a provision that does not exist, or that it never read | Code checks each citation against the text the run gave the model, and writes the pinpoint and the text itself. One repair, then no answer. | `GivenProvisionsTest`, `AnswerValidatorTest`, `AnswerBusinessTest` |
| Wider scope than asked | The model looks into an act that the question leaves out | The limit is applied in code. `look_up_term` may name one act, which can only narrow the limit. A reference into another act shows its address without the text. | `ActLimitBusinessTest`, `GraphLookupTest`, `OneSearchBusinessTest` |
| Runaway cost | The model keeps looking things up | Limits on steps, tokens, time and repeated calls, and on the size of each result | `RunLimitsBusinessTest`, `RunTimeoutBusinessTest`, `OneSearchLimitsBusinessTest`, `LongProvisionBusinessTest` |
| Data leaks | Personal data in a question reaches a log or a trace | The platform's guards and masking, as in the research assistant. The law itself passes both unchanged. | `CorpusGuardsTest`, and platform-core's own tests |

## Known limits

- A valid citation proves that the model had the text, not that its claim follows from it. The reply shows both side by side, and the evals (#247) measure it.
- The guards look for patterns. A reworded injection gets past them; it can spoil one answer, since the agent cannot change or send anything.
- The endpoint has no login. Anyone who can reach the port can spend money on model calls, so it listens only on this machine in the local stack.
