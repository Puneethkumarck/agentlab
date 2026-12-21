# Learnings archive

Entries moved out of `docs/agents/learnings.md` by `/curate-learnings` because no recent issue needed them. They were still true when moved. Nobody reads this file by default: search it when work touches the area an entry names, and move an entry back when an issue needs it again.

## Entries

### Model-supplied text goes into a RestClient URL as a URI variable

#5, 2026-12-17. `RestClient`'s default `DefaultUriBuilderFactory` (`TEMPLATE_AND_VALUES`) encodes a literal `queryParam("titles", title)` value as part of the template. It leaves `+` alone, so `C++` reached Wikipedia as `C  ` and the agent cited the article "C", and it reads `{key}` as a missing variable. Put `"{name}"` in `queryParam` and pass the value to `build(Map)`, which encodes it strictly, and test an adapter with `+` and `{}` in the argument. Also from #5: Spring AI only asks a `ToolCallbackResolver` about an unknown tool name when `spring.ai.tools.resolution.fallback.enabled` is true, and a provider value that is cached must carry its own `fetchedAt`, not take it from the code that reads the cache. Not a check: an ArchUnit rule cannot tell a model-supplied value from a constant in a `queryParam` argument.


### A `default` String-to-String method in a MapStruct mapper runs on every String it maps

#10, 2026-12-17. `WikipediaMapper.plainText` was written for search snippets, but MapStruct picks any mapper method whose signature fits, so it also strips tags from, and HTML-unescapes, every String of `toArticle`: title, URL and the article extract. A page holding `&lt;/tool_result&gt;` therefore reached the model as a real closing tag, which only the fence stopped. Give such helpers a `@Named` qualifier and name it in each `@Mapping` that should use it, and read the generated `*MapperImpl` under `build/generated` when a mapped value looks altered. Not a check: whether a helper should apply to every String is a design choice an ArchUnit rule cannot see.



### Spring map keys with `/` or `:` need the bracket form; a local model in Docker on macOS is CPU-only

#13, 2026-12-18. Spring map keys that hold `/` or `:` (model IDs such as `qwen/qwen4-35b-a3b` in `agentlab.model.prices`) need the bracket form `"[...]"` in YAML and in `SPRING_APPLICATION_JSON`, or the price lookup fails at startup; and a local model in Docker on macOS runs CPU-only, so time one real question in the container before pinning it. Not a check: the first is caught at startup by the integration tests only for keys they load, and the second is a property of the host.


### Platform auto-configuration in Boot 4.2: order after the composite registry, and read common tags from a child registry

#45, 2026-12-18. In Boot 4.2 the `MeterRegistry` bean comes from `CompositeMeterRegistryAutoConfiguration`, not `MetricsAutoConfiguration`, so a `platform-core` auto-configuration that is `@ConditionalOnBean(MeterRegistry)`, or that needs the registry, must name it in `afterName`; without it the bean was silently absent. Common tags (`management.metrics.tags.*`) are applied to each child registry, not to the composite's meter IDs, so a test of the `agent` tag reads a counter from a child such as `OtlpMeterRegistry`, not from the injected composite. A file pulled in by `spring.config.import` takes precedence over the file that imports it, so a library's defaults go in through `TelemetryDefaultsEnvironmentPostProcessor` (lowest but `defaultProperties`), not an import. Not a check: these are library ordering and precedence facts that no rule over our code sees.


### A nested record in `@ConfigurationProperties` binds missing fields to zero, not to the record's defaults

#48, 2026-12-18. When any property under a nested record is set, Boot builds the record from the bound values alone, so the fields left out arrive as `0` or `null`, and a compact-constructor default applies only when the whole record is absent. With `retry` defaults kept only in `AgentModelProperties`, `WireMockProperties`' `agentlab.model.retry.delay` alone gave `multiplier 0.0`, and every research integration test failed at startup. Keep the defaults of a nested settings record in a defaults file (`model-defaults.yml`) so a partial override merges, and test that the file and the record agree (`ModelDefaultsEnvironmentPostProcessorTest`). Not a check because no rule can tell which records an agent overrides in part.


### Format machine-read codes and IDs with `Locale.ROOT`

#50, 2026-12-18. `"AGL-%s-%04d".formatted(...)` uses the JVM's default locale, so under `ar-SA-u-nu-arab` it gave `AGL-RES-٠٠٠٢`; both `ApiErrorCodes` and `ToolErrorCodes` had it, carried over from research. Any string a client, a test or a regex parses (codes, IDs, metric tags) goes through `String.format(Locale.ROOT, ...)`; the two catalogs have a test that sets an Arabic-digit default locale. Not a check yet because a rule that tells parsed strings from log text needs more than a pattern.


### Spring AI 2.1 deprecates every `ChatClient` `toolCallbacks(...)` overload for removal

#51, 2026-12-18. `ChatClientRequestSpec.toolCallbacks(ToolCallback...)`, `(List)` and `(ToolCallbackProvider...)` are all `@Deprecated(forRemoval = true)`; `tools(Object...)` is not and takes `ToolCallback` instances as they are. `AgentArchitectureRules` still wants `toolCallbacks(...)` and forbids `tools(...)`, which takes `@Tool` objects in reflection order, so keep `toolCallbacks(...)` and accept the compile warning until Spring AI removes it (#142 tried the other way and failed the rule). Not a check yet: failing the build on removal warnings is a build-wide decision.


### Spring's core retry cannot wait for `Retry-After`: a per-call `RetryTemplate` policy reads the failure

#75, 2026-12-18. In Spring Framework 7.1, `BackOffExecution.nextBackOff()` takes no argument, so neither `@Retryable` nor a shared `RetryPolicy` can choose a delay from the exception: a 429 waited the same 200 ms as a 5xx and ignored `Retry-After`. `RetryTemplate.execute` calls `shouldRetry(Throwable)` right before `nextBackOff()` on the same thread, so a `RetryPolicy` built per call can record the failure for its back-off to read (`WikipediaRetry`, ADR-0001). `RetryTemplate.invoke(Supplier)` rethrows the last `RuntimeException` unwrapped, so typed exceptions survive. Also compare a parsed wait as a `Duration`: `Duration.toMillis()` overflows above about 9.2e15 s and escaped as `ArithmeticException` in the first draft. Write-up for Spring: `docs/upstream/spring-framework-retry-backoff-cannot-see-failure.md`. Not a check: whether a retry needs the failure's details is a design question about the source.


### Assert a minimum wait with Awaitility's `during`, not timestamps

#75, 2026-12-18. The owner prefers Awaitility for timing tests. Start the blocking call with `CompletableFuture.supplyAsync`, then `await().pollInterval(10 ms).during(wait - 100 ms).atMost(...).until(() -> requestCount == 1)`. That asserts nothing else reaches WireMock for the whole wait. Finish with `assertThat(future).succeedsWithin(...)`, which avoids the checked exceptions of `get`. Awaitility is in the version catalog (`libs.awaitility`) but a module must add it to its test configuration. Not a check: no rule can tell a timing assertion from any other.


### Java's date parsing accepts impossible dates unless the formatter is strict

#87, 2026-12-19. `DateTimeFormatter.RFC_1123_DATE_TIME` and any `ofPattern` formatter resolve in `SMART` mode: `30 Feb` becomes 28 February, `T2400` the next midnight, and RFC 1123 reads the year `26` as year 26, all without an error. Parse outside text with `.withResolverStyle(ResolverStyle.STRICT)` and `uuuu`, expand two-digit years first, and test an impossible date with a full time part, since one without it fails for the missing time and proves nothing. Not a check: no rule can tell a formatter that reads outside text from one that only prints.

