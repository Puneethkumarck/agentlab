package com.agentlab.platform.masking;

import static com.agentlab.platform.masking.LogFixtures.event;
import static com.agentlab.platform.masking.LogFixtures.layout;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MaskingConvertersTest {

  private final LoggerContext context = new LoggerContext();

  @BeforeEach
  void configure() throws Exception {
    var configurator = new JoranConfigurator();
    configurator.setContext(context);
    configurator.doConfigure(getClass().getResource("/masking-test-logback.xml"));
  }

  @Test
  void shouldMaskMessageThroughBootsPattern() {
    // given
    var event =
        event(
            context,
            "Rejected request from {} with key {}",
            null,
            "jane@example.com",
            "sk-ant-api03-AbCdEfGh123456");

    // when
    var line = layout(context, "%m").doLayout(event);

    // then
    assertThat(line).isEqualTo("Rejected request from [EMAIL] with key [SECRET]");
  }

  @Test
  void shouldMaskExceptionMessageAndCause() {
    // given
    var failure =
        new IllegalStateException(
            "lookup failed for jane@example.com",
            new IllegalArgumentException("card 4111 1111 1111 1111"));
    var event = event(context, "Internal failure", failure);

    // when
    var line = layout(context, "%m%n%wEx").doLayout(event);

    // then
    assertThat(line)
        .contains("lookup failed for [EMAIL]")
        .contains("card [CARD]")
        .doesNotContain("jane@example.com")
        .doesNotContain("4111 1111");
  }
}
