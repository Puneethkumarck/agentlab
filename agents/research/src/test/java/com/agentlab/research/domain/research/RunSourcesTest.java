package com.agentlab.research.domain.research;

import static com.agentlab.research.test.fixtures.ExchangeRateFixtures.NOK_EUR_SOURCE;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RunSourcesTest {

  @Test
  void shouldIndexSourcesInFetchOrder() {
    // given
    var sources = new RunSources();

    // when
    var first = sources.add(NOK_EUR_SOURCE);
    var second = sources.add(NOK_EUR_SOURCE);

    // then
    assertThat(first).isZero();
    assertThat(second).isEqualTo(1);
    assertThat(sources.all()).containsExactly(NOK_EUR_SOURCE, NOK_EUR_SOURCE);
  }
}
