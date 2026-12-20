package com.agentlab.repodesk.infrastructure.db.spending;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.NoticeRepository;

import java.time.LocalDate;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class NoticeRepositoryAdapterIntegrationTest extends AgentIntegrationTest {

  private static final LocalDate DAY = LocalDate.of(2026, 3, 5);
  private static final MessageRef FIRST = new MessageRef("C1", "1.2", null);
  private static final MessageRef SECOND = new MessageRef("C1", "1.3", null);

  @Autowired private NoticeRepository notices;
  @Autowired private DSLContext sql;

  @BeforeEach
  void startEmpty() {
    sql.execute("DELETE FROM repodesk.cap_notice");
  }

  @Test
  void shouldGiveOneNoticeToAChannelADay() {
    // given
    notices.claim(DAY, FIRST);

    // when
    var second = notices.claim(DAY, SECOND);

    // then
    assertThat(second).isFalse();
  }

  @Test
  void shouldGiveOneNoticeWhenManyAskAtOnce() {
    // when
    var given =
        IntStream.range(0, 50)
            .parallel()
            .filter(number -> notices.claim(DAY, new MessageRef("C1", "1." + number, null)))
            .count();

    // then
    assertThat(given).isEqualTo(1);
  }

  @Test
  void shouldLetTheSameMessageTryAgain() {
    // given
    notices.claim(DAY, FIRST);

    // when
    var again = notices.claim(DAY, FIRST);

    // then
    assertThat(again).isTrue();
  }

  @Test
  void shouldGiveOneToEachChannel() {
    // given
    notices.claim(DAY, FIRST);

    // when
    var elsewhere = notices.claim(DAY, new MessageRef("C2", "1.2", null));

    // then
    assertThat(elsewhere).isTrue();
  }

  @Test
  void shouldGiveOneOnTheNextDay() {
    // given
    notices.claim(DAY, FIRST);

    // when
    var nextDay = notices.claim(DAY.plusDays(1), SECOND);

    // then
    assertThat(nextDay).isTrue();
  }

  @Test
  void shouldGiveANoticeThatCameBackToTheNextOne() {
    // given
    notices.claim(DAY, FIRST);
    notices.giveBack(DAY, FIRST);

    // when
    var next = notices.claim(DAY, SECOND);

    // then
    assertThat(next).isTrue();
  }
}
