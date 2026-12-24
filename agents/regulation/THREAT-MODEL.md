# Regulation assistant: threat model

Agent 4 answers one question about the law from the acts it holds. This page covers what can go wrong when a model reads text from outside, and which control in code stops each threat (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the question, and the text of the law, which is treated as data although a person chose the files. The US act is XML that names a schema and a style sheet; the parser fetches neither and resolves no external entity. Japan's act is a Word file, of which only the text is read, and a file with an element that is not known is refused.
- **Trusted:** the system prompt, the tool definitions, configuration, and the code that checks citations and writes the reply.
- **The browser:** the web page sends only what a person types or chooses, and only to the agent. What comes back, the law, the model's words and an error, is untrusted text to the page. Other sites open in the same browser are outside the boundary.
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
| Code in a reply runs in the browser | An act, or an answer, holds a script, HTML or a `javascript:` address | The page shows every reply as text and makes a link only of an `http` or `https` address. The content security policy allows only the agent's own scripts and no inline ones. | `Acts.browser.test.tsx`, `webAddress.unit.test.ts`, `SecurityHeadersBusinessTest`, `closed.spec.ts` |
| Another site tricks a person into a paid click | A page shows this one in a hidden frame under a button of its own | The policy and `X-Frame-Options` forbid every frame | `closed.spec.ts`, `SecurityHeadersBusinessTest` |
| Another site asks questions itself | A page in the same browser sends a question to the agent | The API accepts JSON only, a browser asks the agent before it sends JSON for another site, and the agent never allows it | `SecurityHeadersBusinessTest`, `closed.spec.ts` |
| A local act is published | Its file, or a report that quotes it, is committed or built into the image | The file lies in a folder that git and the image build ignore. Reports, evals and recordings are made from committed acts only, and a test looks for provisions of local acts in committed files. | `LocalActsStayLocalTest` |
| The page tells others where it runs | A click on an official text sends the page's address along | `Referrer-Policy: no-referrer`, and the same on each link | `closed.spec.ts`, `Acts.browser.test.tsx` |

## Known limits

- A valid citation proves that the model had the text, not that its claim follows from it. The reply shows both side by side, and the evals (#247) measure it.
- The guards look for patterns. A reworded injection gets past them; it can spoil one answer, since the agent cannot change or send anything.
- The endpoint has no login. Anyone who can reach the port can spend money on model calls, so it listens only on this machine in the local stack.
- The browser's checks go by the name of a site. A hostile site can point its own name at this machine and then counts as the page's own site (DNS rebinding). It could then ask questions, which cost money, and read the law held. That is public, except the text of a [local act](README.md#acts-held-on-one-machine-only), which may not be passed on. A login would stop it, or a list of the names the agent answers to.
- The web server refuses some requests itself, before the agent sees them: one too malformed to read, for example. Its short error page has none of these headers and holds nothing from the agent.
