package com.agentlab.platform.audit;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.RunUsage;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class Slf4jAuditLogTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final RunId RUN_ID =
      new RunId(UUID.fromString("7f1f2c9e-0c55-4c43-9a43-0f3d1c2b7a10"));

  private final Logger logger = (Logger) LoggerFactory.getLogger(Slf4jAuditLog.LOGGER);
  private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
  private final AuditLog audit = new Slf4jAuditLog();

  @BeforeEach
  void attach() {
    appender.start();
    logger.addAppender(appender);
  }

  @AfterEach
  void detach() {
    logger.detachAppender(appender);
  }

  @Test
  void shouldWriteGuardDecisionAsOneJsonLine() {
    // when
    audit.record(
        new AuditEvent.GuardDecision(
            RUN_ID.toString(), GuardStage.INPUT, "pii", GuardVerdict.REFUSED, "email"));

    // then
    assertThat(onlyEvent())
        .isEqualTo(
            JSON.readTree(
                "{\"event\":\"guard_decision\",\"runId\":\"7f1f2c9e-0c55-4c43-9a43-0f3d1c2b7a10\","
                    + "\"stage\":\"INPUT\",\"guard\":\"pii\",\"verdict\":\"REFUSED\","
                    + "\"rule\":\"email\"}"));
  }

  @Test
  void shouldWriteRunStopFromStopListener() {
    // when
    audit.stopped(RUN_ID, RunOutcome.STEP_LIMIT, new RunUsage(3, 1_200, Duration.ofMillis(2_500)));

    // then
    assertThat(onlyEvent())
        .isEqualTo(
            JSON.readTree(
                "{\"event\":\"run_stopped\",\"runId\":\"7f1f2c9e-0c55-4c43-9a43-0f3d1c2b7a10\","
                    + "\"outcome\":\"STEP_LIMIT\",\"steps\":3,\"tokens\":1200,"
                    + "\"elapsedMillis\":2500}"));
  }

  private JsonNode onlyEvent() {
    assertThat(appender.list).hasSize(1);
    return JSON.readTree(appender.list.getFirst().getFormattedMessage());
  }
}
