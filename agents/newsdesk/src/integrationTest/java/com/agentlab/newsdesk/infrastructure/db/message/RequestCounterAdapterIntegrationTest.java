package com.agentlab.newsdesk.infrastructure.db.message;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.NewsdeskIntegrationTest;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RequestCounterAdapterIntegrationTest extends NewsdeskIntegrationTest {

  private static final LocalDate DAY = LocalDate.parse("2026-02-10");

  @Autowired private DSLContext sql;
  @Autowired private RequestCounterAdapter counter;

  @BeforeEach
  void startEmpty() {
    sql.execute("TRUNCATE newsdesk.digest_request_count");
  }

  @Test
  void shouldTakeOnlyAsManyAsTheLimitAlsoAfterARestart() {
    // given
    counter.countUpTo(DAY, 2);
    counter.countUpTo(DAY, 2);

    // when
    var third = new RequestCounterAdapter(sql).countUpTo(DAY, 2);

    // then
    assertThat(third).isFalse();
  }

  @Test
  void shouldCountEachDayByItself() {
    // given
    counter.countUpTo(DAY, 1);

    // when
    var nextDay = counter.countUpTo(DAY.plusDays(1), 1);

    // then
    assertThat(nextDay).isTrue();
  }

  @Test
  void shouldNotPassTheLimitWithManyAtOnce() throws Exception {
    // given
    List<Callable<Boolean>> requests =
        IntStream.range(0, 40)
            .<Callable<Boolean>>mapToObj(_ -> () -> counter.countUpTo(DAY, 5))
            .toList();

    // when
    try (var threads = Executors.newFixedThreadPool(4)) {
      var taken = threads.invokeAll(requests);

      // then
      assertThat(taken).extracting(Future::resultNow).filteredOn(taking -> taking).hasSize(5);
    }
  }
}
