package com.agentlab.newsdesk.infrastructure.db.message;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class DailyAttemptsAdapterIntegrationTest extends NewsdeskIntegrationTest {

  private static final LocalDate DAY = LocalDate.parse("2026-02-10");

  @Autowired private DSLContext sql;
  @Autowired private DailyAttemptsAdapter attempts;

  @BeforeEach
  void startEmpty() {
    sql.execute("TRUNCATE newsdesk.daily_message_attempt");
  }

  @Test
  void shouldCountEachDayByItself() {
    // given
    attempts.count(DAY);

    // when
    var second = attempts.count(DAY);

    // then
    assertThat(second).isEqualTo(2);
    assertThat(attempts.of(DAY.plusDays(1))).isZero();
  }

  @Test
  void shouldKeepTheCountAfterARestart() {
    // given
    attempts.count(DAY);

    // when
    var kept = new DailyAttemptsAdapter(sql).of(DAY);

    // then
    assertThat(kept).isEqualTo(1);
  }

  @Test
  void shouldCountEachOfManyAtOnce() throws InterruptedException {
    // given
    List<Callable<Integer>> failures =
        IntStream.range(0, 20).<Callable<Integer>>mapToObj(_ -> () -> attempts.count(DAY)).toList();

    // when
    try (var threads = Executors.newFixedThreadPool(4)) {
      threads.invokeAll(failures);
    }

    // then
    assertThat(attempts.of(DAY)).isEqualTo(20);
  }
}
