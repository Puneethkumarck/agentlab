package com.agentlab.repodesk.application.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class TypeSafePropertiesTest {

  @Test
  void shouldNotPrintTheKey() {
    // given
    var second = Duration.ofSeconds(1);
    var properties =
        new TypeSafeProperties("url", "typesafe-secret", second, second, 2, second, second);

    // when
    var printed = properties.toString();

    // then
    assertThat(printed).isEqualTo("TypeSafeProperties[url=url, hasApiKey=true]");
  }
}
