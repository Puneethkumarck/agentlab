# Departures from the base Engineering Standards

The base Engineering Standards were written for crypto-swap's payment services. AgentLab is thirteen agent services built by one person to learn and publish, with no end users, no events between services and a model behind every use case. So it keeps most of those standards and departs from them in the places below. The Agent Engineering Standards' "How the base standards apply" table points here. A departure that later grows into a real debate gets its own ADR, which supersedes its section here.

## No end-user authentication

There is no OAuth2, `@Secured` or step-up auth: the agents serve no logged-in users. The threats that matter here are the model's own (injection, excessive agency, data leaks), and the Agent Engineering Standards cover them in AG-G1 to AG-G10.

## No messaging

There is no Kafka, Namastack outbox, listener or outbound event. Each agent is one synchronous service. Where an agent calls another (A2A on day 7), the call is an outbound adapter, not an event. The team Slack agent is the exception: Slack events start its runs ([its ADR-0001](../../agents/repodesk/docs/adr/0001-slack-messages-arrive-over-socket-mode.md)). The news desk will be a second one: a Slack command and a daily job start its runs ([its ADR-0002](../../agents/newsdesk/docs/adr/0002-digests-go-to-one-slack-channel.md)).

## Postgres with pgvector instead of MySQL

Sessions, long-term memory and retrieval all need vector search next to relational data. One Postgres with pgvector holds both, so there is no second store.

## jOOQ instead of Spring Data JPA

Data access uses jOOQ (owner's decision, 2026-12-19). There are no JPA entities and no Spring Data repositories. The rest of the persistence rules stay: adapters live in `infrastructure.db.{aggregate}` behind a domain port, jOOQ's records never leave them, and only Flyway changes the schema (ADR-0004).

## One module per agent, no `-api` or `-client` module

Each agent is one Gradle module under `agents/`. No other service calls an agent through a Java client, so the `-api`/`-client` split would hold nothing. The platform libraries (`platform-core`, `platform-test`, `platform-eval`, `platform-slack`) are libraries, not hexagonal services.

## Version catalog, no Sentry

Versions live in `gradle/libs.versions.toml` instead of `gradle.properties`, because thirteen modules share them. Errors go to the OpenTelemetry traces and Grafana (AG-O1), so there is no Sentry.

## WireMock with dynamic ports and recorded model responses

WireMock stubs run on dynamic ports so modules can test in parallel. Happy-path model conversations (each tool, multi-tool, not found, the injection page) replay reply bodies recorded from the real provider, and the owner refreshes them with the key-gated `recordModelReplies` task (AG-X6). Stop and fault paths (stagnation, refusal, empty reply, outage) stay scripted, because a real model cannot be made to produce them on demand. No test calls a paid API.

## Shared ArchUnit rules, in the fast gate

The hexagonal rules, and the rule that domain code never imports Spring AI or a provider SDK (AG-H1), live once in `platform-test` and run in `make fast` for every agent, instead of each service writing its own.

## Evals outside both gates, gated on pass rate

A model's behaviour is not deterministic, so it is measured, not asserted. Evals are their own key-gated Gradle task, outside `make fast` and `make check` (AG-E12), and they gate on a pass rate against each agent's threshold instead of all-green.

## Helpers that need beans leave the test class too

The base Testing Standards keep methods that need Spring beans in the test class and move only pure factories to `testFixtures`. Here a test class declares only tests, lifecycle methods, `@Bean` and `@DynamicPropertySource` methods, `@MethodSource` providers, overrides of inherited methods, and `@Nested` or `@TestConfiguration` classes, so a reader sees nothing but tests (`TestShapeRules`, #52). Every other helper leaves it:

- A helper that drives the running application (calls its API, resets its state, sets up stubs) is a `protected` method on the abstract base class (`BusinessTest`, `ResearchIntegrationTest`, `TelemetryIntegrationTest`).
- A helper that works on one bean takes the bean as an argument and lives in a fixture class in `testFixtures`, so the fixture stays free of Spring.
- Fakes and records used by tests are top-level classes in `testFixtures`, never nested in a test class.

## Platform-wide settings come from `platform-core`

The base standards keep every setting in the service's own `application.yml`. Here, settings that every agent needs the same way ship in `platform-core`, one `{area}-defaults.yml` per area next to the `EnvironmentPostProcessor` that adds it, today `telemetry-defaults.yml` and `model-defaults.yml`. They sit below the agent's config files, profiles, environment variables and command line, so an agent overrides any default where it sets the value; its `application.yml` holds only what is its own, such as model IDs, prices, budgets and client URLs. One jar still runs in every environment, because the defaults ship inside it. A default that enforces a rule (content capture off for AG-G6, every trace sampled for AG-C1, provider retries off for AG-M8) is overridden only with that rule's reason in a comment. Research's `ObservabilityIntegrationTest` asserts the effective capture and sampling values.

## Retries that honour `Retry-After` use a per-call `RetryTemplate`

The base Architecture Standards retry reads with Spring's `@Retryable` and fixed delays. Spring Framework 7.1's back-off never sees the failure, so the annotation cannot wait for the delay a 429's `Retry-After` asks for. An adapter whose source rate-limits the agent (Wikipedia, #75) therefore retries through a `RetryTemplate` built per call around a `RetryPolicy`. The policy records the last failure, and its back-off reads it: the server's `Retry-After`, a rate-limit delay longer than any 5xx back-off, or the standard's 5xx back-off. The bound stays the standard's and AG-M8's: at most 3 attempts, on 429, 5xx and timeouts only. A 429 that asks for more than the configured maximum wait fails at once instead of waiting less than asked. Adapters whose sources do not send `Retry-After` keep `@Retryable`.
