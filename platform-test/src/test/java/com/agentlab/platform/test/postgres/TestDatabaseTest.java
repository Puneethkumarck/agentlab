package com.agentlab.platform.test.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class TestDatabaseTest {

  @Test
  void shouldLetAnAgentThatWaitsHoldOneConnectionOnly() {
    // given
    var database = new TestDatabase("localhost", 5432, "test_1", "someone", "secret");
    var expected =
        Map.of(
            "spring.datasource.url", "jdbc:postgresql://localhost:5432/test_1",
            "spring.datasource.username", "someone",
            "spring.datasource.password", "secret",
            "spring.datasource.hikari.minimum-idle", "1",
            "spring.datasource.hikari.idle-timeout", "10000");

    // when
    var settings = database.settings();

    // then
    assertThat(settings).isEqualTo(expected);
  }
}
