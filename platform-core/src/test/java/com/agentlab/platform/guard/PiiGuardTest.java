package com.agentlab.platform.guard;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiGuardTest {

  private final PiiGuard guard = new PiiGuard();

  @Test
  void shouldNameRuleOfFirstPiiFound() {
    // when
    var found = guard.check("Mail me at jane@example.com about 100 NOK");

    // then
    assertThat(found).contains("email");
  }

  @Test
  void shouldPassTextWithoutPii() {
    // when
    var found = guard.check("What is 100 NOK in EUR on 2026-12-16?");

    // then
    assertThat(found).isEmpty();
  }
}
