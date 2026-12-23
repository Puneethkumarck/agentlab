package com.agentlab.newsdesk;

import static com.agentlab.newsdesk.test.fixtures.DigestMessageFixtures.NO_NEWS_ON_THE_THIRD;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class DigestMetricsBusinessTest extends ScheduledBusinessTest {

  private static final String LAST_DAILY = "agentlab.digest.last.daily";

  @Test
  void shouldCountTheDailyMessageAndKeepItsTimeAfterARestart() {
    // given
    var noon = Instant.parse("2026-02-04T12:00:00Z");
    startWithSlack();
    slack.awaitAction(NO_NEWS_ON_THE_THIRD);
    awaitJobRuns(2);
    var sent =
        meters()
            .get("agentlab.digest.messages")
            .tags("started_by", "JOB", "status", "SENT")
            .counter()
            .count();
    stop();

    // when
    startWithSlack();

    // then
    assertThat(sent).isOne();
    assertThat(meters().get(LAST_DAILY).gauge().value()).isEqualTo(noon.getEpochSecond());
  }

  @Test
  void shouldSayZeroWhenThereWasNoDailyMessage() {
    // given
    setClock("2026-12-23T12:00:00Z");

    // when
    startWithSlack();

    // then
    assertThat(meters().get(LAST_DAILY).gauge().value()).isZero();
  }

  @Test
  void shouldMeasureNoDailyMessageWithoutSlack() {
    // when
    start();

    // then
    assertThat(meters().find(LAST_DAILY).gauge()).isNull();
  }
}
