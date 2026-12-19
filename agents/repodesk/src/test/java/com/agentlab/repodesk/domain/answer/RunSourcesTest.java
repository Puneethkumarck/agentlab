package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class RunSourcesTest {

  private static final Source README = new Source("README.md", "https://github.com/acme/shop/r");
  private static final Source LIMITS = new Source("Limits.java", "https://github.com/acme/shop/l");

  private final RunSources sources = new RunSources();

  @Test
  void shouldNumberSourcesFromOneAndKeepTheNumberOfOneReadAgain() {
    // when
    var numbers = List.of(sources.add(README), sources.add(LIMITS), sources.add(README));

    // then
    assertThat(numbers).containsExactly(1, 2, 1);
    assertThat(sources.all()).containsExactly(README, LIMITS);
  }
}
