package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.config.StartedNewsdesk.CHANNEL;
import static java.util.stream.Collectors.toSet;
import static org.awaitility.Awaitility.await;

import com.agentlab.newsdesk.test.config.StartedNewsdesk;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.clock.MovableClock;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import io.micrometer.core.instrument.MeterRegistry;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

abstract class ScheduledBusinessTest {

  private static final String[] SLACK_ON = {
    "--application.slack.app-token=" + StandInSlack.APP_TOKEN,
    "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN,
    "--application.slack.call-retry-delay=10ms",
    "--newsdesk.slack.channel=" + CHANNEL
  };

  protected final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());
  private final List<StartedNewsdesk> running = new ArrayList<>();

  protected StandInSlack slack;
  protected MovableClock clock;
  protected int daysBack;
  private TestDatabase database;

  @BeforeEach
  void startAtNoonOnTheDayAfterAReadyOne() {
    SharedWireMock.server().resetAll();
    anthropic.delayEveryReply(Duration.ZERO);
    slack = StandInSlack.start();
    database = SharedPostgres.newDatabase();
    clock = new MovableClock(Instant.parse("2026-02-04T12:00:00Z"));
    daysBack = 1;
  }

  @AfterEach
  void stopEverything() {
    stop();
    slack.close();
  }

  protected void setClock(String time) {
    clock.advance(Duration.between(clock.instant(), Instant.parse(time)));
  }

  protected StartedNewsdesk startWithSlack(String... settings) {
    return start(Stream.concat(Stream.of(SLACK_ON), Stream.of(settings)).toArray(String[]::new));
  }

  protected StartedNewsdesk start(String... settings) {
    var often =
        Stream.of(
            "--application.schedule.sendDailyDigest.initial-delay=PT0S",
            "--application.schedule.sendDailyDigest.fixed-delay=PT0.05S",
            "--newsdesk.slack.days-back=" + daysBack);
    var started =
        StartedNewsdesk.start(
            database,
            slack,
            clock,
            Stream.concat(often, Stream.of(settings)).toArray(String[]::new));
    running.add(started);
    return started;
  }

  protected void stop() {
    running.forEach(StartedNewsdesk::close);
    running.clear();
  }

  protected void awaitJobRuns(int count) {
    var sql = running.getFirst().context().getBean(DSLContext.class);
    var starts = new HashSet<String>();
    await()
        .atMost(Duration.ofSeconds(20))
        .pollInterval(Duration.ofMillis(20))
        .until(() -> {
          starts.addAll(
              sql.fetch("SELECT locked_at::text AS at FROM newsdesk.shedlock").stream()
                  .map(row -> row.get("at", String.class))
                  .collect(toSet()));
          return starts.size() > count;
        });
  }

  protected List<String> statuses() {
    return running
        .getFirst()
        .context()
        .getBean(DSLContext.class)
        .fetch("SELECT status FROM newsdesk.digest_message ORDER BY created_at, status")
        .getValues("status", String.class);
  }

  protected void execute(String statement) {
    running.getFirst().context().getBean(DSLContext.class).execute(statement);
  }

  protected MeterRegistry meters() {
    return running.getFirst().context().getBean(MeterRegistry.class);
  }
}
