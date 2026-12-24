# Learnings

Things an agent discovered while working an issue, which the next agent would otherwise have to discover again. `/issue-to-pr` reads this file before proposing a change and adds to it in step 5. `/curate-learnings` keeps it short.

## What belongs here

A fact that is true of this repo and not obvious from the code, the ADRs, `CONTEXT.md`, `docs/agents/harness.md` or the standards. For example: a check that fails for a reason its message does not give, a tool that behaves differently here than its docs say, a step that costs a review round when skipped.

Leave out what happened on one issue (that is in the pull request), and what the code or a doc already says.

## The ladder: a learning goes as high as it can

1. **A check.** A lint rule, ArchUnit rule, hook, test or build task that fails when the mistake is made. It never needs remembering again. This is the best home.
2. **A rule.** A line under `## Rules from learnings` in `docs/agents/harness.md` (capped at 15 lines), a standard, or an ADR, when the learning is a rule for every change but cannot be checked mechanically.
3. **An entry here.** Only when it is neither. Each entry says why it cannot be a check.

A learning that can become a check, but whose check is not built yet, stays here with `check pending: #<issue>`. That issue's last acceptance criterion deletes the entry. Pending entries do not count against the cap.

## The cap

At most **40 entries** (`harness.md` may set another number). Every agent reads this whole file at the start of every issue, and each extra rule lowers the odds that all of them are followed. When an addition takes the file over the cap, the next `/issue-to-pr` run curates it down to 30 before picking an issue. Curation moves entries no recent issue needed to `docs/agents/learnings-archive.md`: search it when work touches an area this file does not cover.

## How to add one

- One entry per learning, newest at the bottom, in this form:

  ```markdown
  ### <the learning in one line>

  #<issue>, <YYYY-MM-DD>. <What happens, and what to do about it. Two or three sentences, with file paths or commands.> Not a check because <reason>.
  ```

- When a learning is already here, sharpen that entry rather than adding a second one.
- When an entry turns out to be wrong or no longer true, delete it.

## Entries

### The base standards' Feign-era rules still apply to agents: walk their checklists before apply

#4, 2026-12-17. Code review raised 9 findings from base-standard rules the first draft skipped, because their text is written for Feign and payment services: MapStruct at every layer boundary (tool arguments, tool results and API responses too), one `@RestControllerAdvice` returning `ApiError`, the client rules on a `RestClient` adapter (2 s connect and 5 s read timeouts, `@Retryable` on 5xx or timeout, typed exceptions in `domain.exceptions`, `application.clients.<name>.url`), and AG-H6's ban on pass-through domain services. Before writing production code, go through the checklist at the end of `docs/agents/standards/coding-standards.md` and the agent standards' "Base standard area" table. A `@Retryable` adapter is proxied, so its test injects the port, not the class. Not a check because these rules cover design choices (whether a mapper or a service is warranted) that ArchUnit cannot see; exception placement and private constructors are now checked by `AgentArchitectureRules`.

### Spring AI's tool loop: `returnDirect` is per turn, and hooks go on the manager or an inner advisor

#7 to #10, #137 and #159, 2026-12-17. `DefaultToolCallingManager` ANDs `returnDirect` across all tools of one turn and reads it before they run, so a `returnDirect` tool beside another does not end the loop, and an engine must prefer a recorded final answer over the run's stop outcome. To change the framework's loop, wrap the `ToolCallingManager` bean or add a `CallAdvisor` ordered `ToolCallingAdvisor.DEFAULT_ORDER + 1`. A hand-written loop must catch `ToolCallLimitExceededException` and apply every per-reply platform rule itself, right after `afterModelCall`. Test what the model sees after a failed tool with the real manager and a scripted model, never a mocked manager. The full text is in the archive. Not a check: this is library behaviour, not a pattern in our code.

### Spring AI 2.1 drops an Anthropic reply with empty content: read replies through `ModelReplies`

#11 and #29, 2026-12-17. `AnthropicChatModel` returns `new ChatResponse(List.of())` for any reply whose `content` is empty (a refusal, or an empty `end_turn`), losing its finish reason and usage, so `getResult()` is `null`. `platform-core`'s `AnthropicEmptyReplyInterceptor`, installed by an `AnthropicHttpClientBuilderCustomizer` bean in `AgentModelAutoConfiguration` (#48), gives such a reply one empty text block so Spring AI keeps both; other providers may still return no generation. An agent reads a reply's assistant message with `ModelReplies.output(reply)` (empty for no generation, blank text, or thinking only); `AgentArchitectureRules.modelRepliesReadThroughModelReplies` fails on any `ChatResponse.getResult()` call. Never send an empty assistant message back: the Messages API rejects it. Stub the exact edge-case body (`AnthropicStubs.refusal()`, `emptyReply()`) in a business test under both loops. Write-up for Spring AI: `docs/upstream/spring-ai-anthropic-empty-refusal.md`. Kept as an entry beside its check because the interceptor and the empty-assistant-message rule are library facts no rule sees.

### Spring AI's retry and error types differ by provider: count every layer's attempts

#11, 2026-12-17. `spring.ai.retry.max-attempts` goes to `RetryPolicy.maxRetries`, so `1` means two calls; `0` switches it off. Spring AI uses that retry only for Ollama (and other `RestClient` providers), whose errors arrive as `TransientAiException` (5xx and `spring.ai.retry.on-http-codes`) or `NonTransientAiException` (other 4xx, including 408 and 429 unless listed), never as `RestClientResponseException`. The Anthropic and OpenAI SDKs retry on their own (`max-retries`, default 2, including 408 and 409). Spring Framework's `RetryTemplate` wraps every failure, retryable or not, in a checked `RetryException`. A resilience change must test each provider (`CHAT_MODEL`) with request counts on a stubbed server, as `OllamaResilienceIntegrationTest` does; the first draft of #11 tested Anthropic only and both reviewers found the Ollama path broken. Not a check: which layer retries is configuration per provider, which only a per-provider test sees.

### A paid task is a `JavaExec`, priced from Spring AI usage with cache tokens taken out

#14, 2026-12-17. The root build removes `ANTHROPIC_API_KEY` from every `Test` task, and `coverageVerification`, part of `make check`, runs every `Test` task, so write a key-gated job as a `JavaExec` over its own source set, as `:agents:research:eval` is, and hook that source set's compile into `fast`. `Usage.getPromptTokens()` includes both cache counts for Anthropic, so take them out to price uncached input; each call's usage is its own, not cumulative. Eval cases must not reuse a tool description's example (AG-P7). The full text is in the archive. Not a check: which task may see a key, and which examples a description uses, are choices no rule reads.

### A test that reads anything outside its source set must declare it as a task input, or it stays up to date

#42, #15 and #87, 2026-12-19. Gradle reruns a `Test` task only when its declared inputs change. A test that reads the task's environment (`System.getenv`), a file outside the module (`compose.yaml`, `.github/workflows/eval.yml`) or another build setting passes once, then stays UP-TO-DATE or FROM-CACHE while the thing it guards changes. #42's code review found its key guards green after the build reverted to blank keys. Declare it in the task: `inputs.files(...)` for a file, and `inputs.property(...)` with a value derived from the setting for an environment (names only, never secret values), as `agents/research/build.gradle` and the root `Test` block do. When `application.yml` reads a developer's environment variable that points at private or live data (`NEWSDESK_CORPUS_DIR`, #87), remove the variable from every `Test` task instead, as `agents/newsdesk/build.gradle` does, or an integration test reads that data on the owner's machine. Not a check because no rule can see which files or settings a test body reads.

### ArchUnit's freeze store: a temp store must clear the build's system property, and a new module needs its store written by hand

#52 and #87, 2026-12-19. The root build passes each module's store as `-Darchunit.freeze.store.default.path`, and an `archunit.*` system property overrides `ArchConfiguration.setProperty`, so a test that freezes into a `@TempDir` checked against the real store instead and emptied it; clear the property and `reset()` the configuration first, as `FrozenTestShapeTest` does. A new module's `ModuleTestShapeTest` fails until its store exists, and `allowStoreCreation` does not help, because the test asserts the stored rule before ArchUnit would create it (#87): write `src/test/archunit-store` by hand, an empty file named with a new lowercase UUID and a copy of another module's `stored.rules` pointing at that UUID, and commit both. JUnit's `@MethodSource` with no value reads as `{""}` in bytecode, not an empty array. Not a check: which configuration a test sees is decided at run time by the JVM's properties.

### Spring AI 2.1 chat options: copy with `mutate()`, expect `null` tool callbacks, ask for JSON with `outputSchema`

#77 and #98, 2026-12-18. Copy options per call with `options.mutate().build()`. `AnthropicChatOptions.getToolCallbacks()` returns `null`, not an empty list, when no tools are set. Native structured output is `outputSchema(json)`, and the schema needs `"additionalProperties": false`. A model call that bypasses the agent's `ChatClient` needs its own test of the body on the wire. A stand-in `ChatModel` written as a lambda drops the tool context, and with it the run's limits and guards, without a word: give it `getOptions()`, as `StageFixtures.slow` does. The full text is in the archive. Not a check: these are library behaviours, and which call sites bypass the `ChatClient` is a design fact.

### A program that boots an agent overrides `application.yml` with `--` arguments, not `SpringApplicationBuilder.properties`

#78, #81 and #193, 2026-12-18. `SpringApplicationBuilder.properties(...)` has the lowest precedence, so `application.yml` wins and a paid run went to the live APIs. Pass overrides as arguments (`CommandLineOverrides.merged`), and make a paid program prove that its stubs were hit, as `RecordingCheck` does. A WireMock proxy to a live API needs `preserveUserAgentProxyHeader(true)`, or Wikipedia answers 403, and `bindAddress("127.0.0.1")`, or its `/__admin/requests` shows the API key of each request to the network. A program that uses `SharedWireMock` must stop it at the end, or the task never ends. The full text is in the archive. Report: `docs/upstream/wiremock-proxy-drops-user-agent.md`. Not a check: which program needs to override which setting is configuration no rule reads.

### Settle the model request before handing off for a recording

#93, 2026-12-19. The owner records before the review round, so a finding that changes a prompt, the schema, the model options or a fixture day voids the recordings and costs another hand-off. When the prompts are the change, hold the review round before the paid eval and the recording: in #260 three findings reworded the rule after an eval had started. Before the hand-off, read the rendered request once against the fixture days: prompt examples that mirror a fixture item (a sponsorship, a trading game) pass `DigestPromptsTest`, which compares only exact titles and teasers. Look most closely at an item that was added to test one clause of the rule: an example of that clause gives its answer away (#103). Not a check because it is a judgement about meaning.

### When a tool result is cut, the model must be able to reach what was cut

#143, 2026-12-19. The first draft cut a page of 30 items to the 8 that fit, while `next` pointed past all 30, so an answer could leave out issues without a word; a test had even pinned it. Make pages small enough to fit, shorten long texts instead of dropping items, and name what is left out (`ShownPage` in the team Slack agent). Not a check because only the meaning of a result shows what is out of reach.

### What goes into a prompt is stored: the recorded history exports every message

#144, 2026-12-19. `PayloadRecorder` writes each model call's messages to a log record (ADR-0002), and Docker exports those to Loki. A test of span attributes and console output does not see it, so "nothing is stored" looked proven while a Slack thread was kept. Put text that must not be stored under `PayloadRecorder.WITHHELD` in the message's metadata, and assert on an `InMemoryLogRecordExporter`, as `AnswerTraceBusinessTest` in the team Slack agent does. Not a check because only the issue says which text may be kept.

### Spring AI logs a tool's name at info, also one the model made up

#145, 2026-12-19. The default `ToolCallback.call(String, ToolContext)` does it, so people's text can reach the log although our own lines leave it out. A callback built for an unknown name overrides that method, as `UnknownToolResolver` does. Read the output of a run with made-up names, not only our log statements. Not a check because the line comes from the library. Report: `docs/upstream/spring-ai-tool-callback-logs-model-written-name.md`.

### Search the standards with `grep -r` and quoted globs

#145 and #351, 2026-12-24. The copies in `docs/agents/standards/` are ignored by git, so `git grep` finds nothing there, and in zsh an unquoted glob without a match stops the command. One such empty search hid the rule against retrying writes until the review. The whole command stops, also for the folders that do exist (#351), so start a search over several globs with `setopt nonomatch`, and never read its silence as "nothing found". Not a check because it is about how to search.

### Before a proposal is validated, look up each changed term in `openspec/specs` and the `CONTEXT.md` files

#173, #148, #149, #152 and #153, 2026-12-20. Reviews kept finding an older requirement, scenario or glossary entry that the change made untrue. `grep -rn "<term>" openspec/specs agents/*/CONTEXT.md` for each name, setting and behaviour that changes, and add a MODIFIED requirement for each hit. A change that stops or adds something (a limit, a service, a setting) also breaks sentences that do not name it: search for `always`, `only`, `exactly` and `every` too. Check new names, endpoints and commands included, against the `_Avoid_` lists. The same holds for a requirement worded for every stage or every run: #100 left "a stage still invalid ends the run" untouched, and reused the resumed step cap without working out a run that had moved to the fallback model. Not a check because only a reader sees that a sentence is no longer true.

### Try an eval pattern on real wrong replies: a "no" must also forbid a "yes"

#147 and #319, 2026-12-22. A fact such as `\bno\b|\bnot\b` also matches "Yes, it runs on every pull request, not only at night", so a wrong answer passes. Where the right answer is no, forbid a reply that opens with "yes", and try each new key on a wrong answer as well as on a right one. With several patterns on one reply, a loose one hides behind a strict one: give each pattern a wrong answer that fails on it alone, as `ScenarioSet` of the study coach demands (#268). Not a check because only the author of a key knows which way its answer goes. In #319 the old prompt passed 4 of 6 new scenarios written to catch it, and three of those passes were wrong. Play new scenarios with the old prompt first, read the replies that pass, and add their sentences as bad replies before writing the new prompt. When the checks still change later, grade the saved replies of both prompts with the first and the last checks, which is free.

### Testcontainers does not follow the docker context: start its tests through `make`, or set `DOCKER_HOST`

#152, 2026-12-20. `docker` commands work while every Testcontainers test fails with "Could not find a valid Docker environment", because Testcontainers reads `DOCKER_HOST`, `~/.testcontainers.properties` and `/var/run/docker.sock`, which on the owner's Mac point at a stopped Docker Desktop. The Makefile takes the address from the docker context; with `./gradlew` alone (single test classes, the team Slack agent's evals) set `DOCKER_HOST=$(docker context inspect -f '{{.Endpoints.docker.Host}}')` first. Do not edit the file in the home folder. Not a check because it depends on the machine.

### Spring AI sorts the fields of a tool's schema by name, whatever their order in the record

#170, 2026-12-20. The model fills in the arguments of a tool in the order of the schema. `JsonSchemaGenerator` (2.1.0) sorts them, so a field that the model must decide first, such as the kind of an answer, came after the text it decides about. Put `@JsonPropertyOrder` on the arguments record and assert the order in the sent request, as `ModelRequestBusinessTest` does. Not a check for every tool because only the author knows whether the order matters.

### An advisor inside the tool loop only ever adds to the conversation, and what it adds stays

#204, 2026-12-20. An advisor added a user message to one request and left it out of the next. All tests and a paid eval passed. Yet on Claude Opus 5.5 a changed history makes the thinking after it invalid, which "might or might not" return a 400, and it breaks a cache of the conversation and records the whole history again. Keep what an advisor adds in the `RunContext` and repeat it at the same place, as `FinishNoticeAdvisor` does. Not a general check because each advisor needs its own two-request test; `CachedConversationBusinessTest` holds both of ours.

### The README drawings are generated: change `docs/figures/*.py`, never the SVG

#239, 2026-12-22. The words in the drawings are outlined letters, so a search for text in the SVG files finds only the `aria-label`. The run edited six drawings by hand, and the next redraw would have brought the old words back. Change the module's file in `docs/figures/` and run `draw.py` with the Patrick Hand font, as its docstring says; an unchanged figure comes out byte for byte the same. Without the font (#383), the committed SVGs hold every letter's outline and, in the `x` offsets, its width: a stand-in font built from them is right once all figures redraw unchanged. Not a check because redrawing needs `uv` and a font that is not in the repository.

### A clause added to a prompt rule needs an eval item that only this clause decides

#239, 2026-12-22. The new relevance rule let changes to a settlement network in, and a later sentence threw them out again. All six variants still scored 7 of 7, because no item of the fixture days touched the clause; a reviewer found it by reading. Before the paid run, give each new "in" or "out" one item that falls the other way without it. Not a check because no tool can tell which clause an item tests.

### A question written to need one variant is often answered by the simpler one too: decide beforehand how to deal with that

#247 and #317, 2026-12-23. The deciding questions of the regulation eval, 11 and later 6 over two references, were written so that only following references should find the answer. Search alone answered all 17: the model knows the law and searches for what the reference would have given, so they cannot show a gain. Running the simpler variant first and keeping what it fails makes a gain visible, but then the choice of questions helps to decide the result; ADR-0004 of the regulation assistant ruled it out for that reason. Settle which of the two is wanted before the questions are written, and say it beside the result. Not a check because it is a judgement about what the comparison should show.

### A publisher's markup is a hint: read every kind of row a parser makes from it against the source

#252, 2026-12-22. The GENIUS Act's official XML marks definitions, and two of the marked places only mention or borrow the term. The run had compared all references with the law's text but taken the defined terms on trust, so both reviewers found them. After writing a parser, print each kind of row it stores (provisions, references, terms) next to its source and read them all once, or a sample when there are many. Not a check because only reading tells whether the source's own mark is right.

### An 8-bit model's score for a text depends on the other texts in its batch

#253, 2026-12-22. The quantised ONNX files measure the range of their numbers per batch, so the same question and provision scored 7.62 in a batch and 7.56 alone. Scored one by one instead of 20 at a time, two of three rerankers changed the order enough to move the result by 1 or 2 of 62 provisions. When such a model is measured or compared, fix the batch, write it down, and read a difference of that size as none. Not a check because it is about how a result is read.

### LangGraph4j copies the state between steps, and its Spring AI serializer loses the model's reasoning

#310, 2026-12-22. The copy goes through the serializer even when nothing is saved, so whatever the serializer leaves out is gone after one step. Register an own serializer for every type whose fields matter, as `LoopState` does, and compare a copied message with the original. Not a check because it is about one library. Report: `docs/upstream/langgraph4j-spring-ai-drops-reasoning.md`.

### Tests borrowed from one engine must also show that the other engine ran

#310, 2026-12-22. The new variant ran all business tests of the old one and compared every request with it. All of them would have stayed green had the setting still started the old engine, because sameness was all they asked for. Add one test on something only the new engine leaves behind, such as its spans (`LangGraphRunTelemetryBusinessTest`). Not a check because only the author knows what sets the engines apart.

### Compare the versions of saved state before reading it, and keep the result apart from it

#311, 2026-12-22. The saved run had a format number so that an old one starts anew, but the code read the state first and compared second. LangGraph4j's store decodes every step of a run at once, so after a library upgrade the read itself would have failed and the number would never have been looked at. Both reviewers found it. Keep what decides (question, versions, outcome) in a row of your own, and test with a state that cannot be read. Not a check because no tool knows which read comes too early.

### A dropped connection to an agent a test started can be another program on the same port

#312, 2026-12-22. "header parser received no bytes" came from OrbStack: it listened on 127.0.0.1:49158, and macOS gave the agent the same port on all addresses, so `localhost` reached OrbStack. The agent's log showed no request. `OtherVariant` of the regulation assistant now binds to 127.0.0.1, which makes the system pick a free port; the `@SpringBootTest` agents do not yet. It happened again in #385: a coach test got `text/plain` from another program on 127.0.0.1. Compare `lsof -nP -iTCP:<port>` before calling such a failure flaky. check pending: #398

### Postgres refuses text that holds the character NUL

#314, 2026-12-22. JSON may carry `\u0000`, and no request check stops it, so storing a question as `text` would have turned such a question into a server error on a path that worked before. The code review found it; no test had tried. When text from outside goes into a `text` or `jsonb` column for the first time, take the character out or refuse the request, and test with it. Not a check because no tool knows which text comes from outside.

### A regular expression that reads text of any length needs a test with 60,000 characters and no space

#330, 2026-12-23. `[class]+@` tries every start in a run, so its time grows with the square of the run: the email rule took 16 s for 64,000 letters, and its guard timed out on 4,001 in CI. `(?:\.[class]+)*` recurses once for each repeat and ends in a `StackOverflowError`. Start at the edge of the run with a lookbehind, add `\G` or an address that touches the last match is missed, and bound the repeated group. Compare the old and the new pattern on random text before trusting a rewrite. Not a check because no rule can tell which pattern reads text from outside. The bug first showed as one test that failed now and then in CI: read such a failure before calling it flaky.

### Gradle's `tarTree` turns hard links into empty files

#356, 2026-12-23. The code review found eight empty files in the pnpm the build had unpacked; installs still worked. Unpack a downloaded archive with the system's `tar` (`InstallPnpm` in `agents/regulation/web.gradle`). Not a check because `tarTree` is right for archives without hard links. Report: `docs/upstream/gradle-tartree-hard-links-empty.md`.

### Vitest 5's `toHaveTextContent` compares the whole text

#356, 2026-12-23. Unlike jest-dom's, it takes no part of the text and no regular expression, and each wrong one waits about 15 s before it fails. Give a message its whole sentence; for one fact among others, look it up with `getByText(…, { exact: true })`. Not a check because the test fails by itself; this saves the detour.

### A bean that starts by itself also starts in an agent's command-line tools

#346, 2026-12-23. `LabelTool` of the news desk boots the agent lazily and without a database. A `SmartLifecycle` bean, a meter or a bean with `@Scheduled` is created all the same, with everything it needs: the Slack connection pulled in the database, and the tool no longer started. The full gate found it, since the targeted runs named only new test classes. After adding such a bean, run the agent's whole `integrationTest` task, and leave the bean's auto-configuration out of tools that do not need it. Not a check because `LabelToolIntegrationTest` already is one; it only runs late.

### A Spring Boot test with a Slack connection needs `@DirtiesContext`

#347, 2026-12-23. Spring's test cache stops the beans of an application no test class is using, and starts them again when a class needs it. `SlackSocket` cannot start twice: "Failed to start bean 'slackSocket'", with a `RejectedExecutionException`. It shows only when several test classes run together, so the full gate found it. Extend `SlackBusinessTest` of the agent, which carries the annotation, and run the agent's whole `businessTest` task before the gate. Not a check because which application a class shares depends on its settings and on the order of the classes.

### A test that something is blocked can pass because something else blocks it

#357, 2026-12-23. A page made up with Playwright's `route` never loaded the agent in its frame, headers or not, so the frame test would have passed without them. Take the protection away once and see the test fail; use a real second server as the other site (`web/e2e/otherSite.ts`). Spring 7 answers a CORS preflight it does not allow with 200 and no `Access-Control-Allow-*` header, not with 403. Not a check because no tool knows why a request failed.

### TanStack Query pauses a retry while the tab is hidden, also with `networkMode: "always"`

#359, 2026-12-24. Its retry waits until the page is visible, so coming back to the tab sends the call. For a call that costs money the page waits by itself (`useAsking.ts`). Such a wait outlives the component: a component test that ends while one runs sends its next try into the following test, so let the call finish first. Not a check for every call, because free calls may rest in a hidden tab; the question has a test.

### A completeness test that shares the reader's word list misses what the reader misses

#384, 2026-12-24. The reader of Japan's act, the test that it drops no place and the rule that draws the forty samples all left out "the following Chapter", so all three agreed. Take the test's pattern from the text (list every word that follows "preceding" or "following"), not from the reader. After a change to a reader, also print every reference of all acts with the old and the new code and read the difference. Not a check because no tool knows which words a law may use.
