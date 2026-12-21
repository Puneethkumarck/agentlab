package com.agentlab.newsdesk.infrastructure.engine;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.ORDINARY_DAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.checkpoint.CheckpointKey;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RequestKeysTest {

  private static final NewsDay DAY = dayOf(ORDINARY_DAY);
  private static final CheckpointKey KEY =
      RequestKeys.of(DAY, Variant.CHAIN, "primary", "select@v1");

  static Stream<CheckpointKey> otherRequests() {
    var items = DAY.items();
    return Stream.of(
        RequestKeys.of(DAY, Variant.BASELINE, "primary", "select@v1"),
        RequestKeys.of(DAY, Variant.CHAIN, "other", "select@v1"),
        RequestKeys.of(DAY, Variant.CHAIN, "primary", "select@v2"),
        RequestKeys.of(
            new NewsDay(DAY.date().plusDays(1), items), Variant.CHAIN, "primary", "select@v1"),
        RequestKeys.of(
            new NewsDay(DAY.date(), items.subList(1, items.size())),
            Variant.CHAIN,
            "primary",
            "select@v1"));
  }

  @Test
  void shouldGiveTheSameRequestTheSameKey() {
    // when
    var again =
        RequestKeys.of(new NewsDay(DAY.date(), DAY.items()), Variant.CHAIN, "primary", "select@v1");

    // then
    assertThat(again).isEqualTo(KEY);
    assertThat(again.agent()).isEqualTo("newsdesk");
  }

  @ParameterizedTest
  @MethodSource("otherRequests")
  void shouldGiveAnotherRequestAnotherKey(CheckpointKey other) {
    // when
    var isSame = other.equals(KEY);

    // then
    assertThat(isSame).isFalse();
  }
}
