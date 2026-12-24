package com.agentlab.platform.test.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;

class LoopbackAddressTest {

  private final SpringApplicationBuilder agent =
      new SpringApplicationBuilder(PropertyPlaceholderAutoConfiguration.class)
          .web(WebApplicationType.NONE);

  @Test
  void shouldGiveAnAgentTheLoopbackAddress() {
    // when
    try (var started = agent.run()) {

      // then
      assertThat(started.getEnvironment().getProperty("server.address")).isEqualTo("127.0.0.1");
    }
  }

  @Test
  void shouldLeaveALoopbackAddressThatATestNames() {
    // when
    try (var started = agent.run("--server.address=::1")) {

      // then
      assertThat(started.getEnvironment().getProperty("server.address")).isEqualTo("::1");
    }
  }

  @ParameterizedTest
  @ValueSource(strings = {"0.0.0.0", "::", "192.0.2.1", ""})
  void shouldRefuseToStartAnAgentThatListensElsewhere(String address) {
    // when
    var thrown = catchThrowable(() -> agent.run("--server.address=" + address));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("server.address is '" + address + "'");
  }
}
