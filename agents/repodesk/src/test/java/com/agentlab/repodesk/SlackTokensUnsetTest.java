package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SlackTokensUnsetTest {

  @ParameterizedTest
  @ValueSource(strings = {"SLACK_APP_TOKEN", "SLACK_BOT_TOKEN"})
  void shouldNotSeeASlackTokenInTheTestEnvironment(String token) {
    // when
    var value = System.getenv(token);

    // then
    assertThat(value).as(token).isNull();
  }
}
