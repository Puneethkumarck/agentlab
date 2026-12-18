package com.agentlab.platform;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ProviderKeysUnsetTest {

  @ParameterizedTest
  @ValueSource(strings = {"ANTHROPIC_API_KEY", "OPENAI_API_KEY", "NVIDIA_API_KEY"})
  void shouldNotSeeProviderKeyInTestEnvironment(String key) {
    // when
    var value = System.getenv(key);

    // then
    assertThat(value).as(key).isNull();
  }
}
