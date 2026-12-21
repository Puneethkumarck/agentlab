package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TokensUnsetTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"GITHUB_READ_TOKEN", "SLACK_APP_TOKEN", "SLACK_BOT_TOKEN", "TYPESAFE_API_KEY"})
  void shouldNotSeeARealTokenInTheTestEnvironment(String token) {
    // when
    var value = System.getenv(token);

    // then
    assertThat(value).as(token).isNull();
  }
}
