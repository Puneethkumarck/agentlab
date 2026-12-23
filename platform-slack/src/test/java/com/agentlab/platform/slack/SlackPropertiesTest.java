package com.agentlab.platform.slack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

class SlackPropertiesTest {

  private static final Duration SECOND = Duration.ofSeconds(1);

  @ParameterizedTest
  @CsvSource({"'', xoxb-secret, SLACK_APP_TOKEN", "xapp-secret, '', SLACK_BOT_TOKEN"})
  void shouldNameTheMissingTokenWhenOnlyOneIsSet(String app, String bot, String missing) {
    // when/then
    assertThatThrownBy(() ->
            new SlackProperties(
                "url", app, bot, SECOND, SECOND, SECOND, SECOND, SECOND, SECOND, SECOND))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            missing + " is missing; set both Slack tokens, or neither to run without Slack");
  }

  @Test
  void shouldRunWithoutSlackWhenTheAgentSetsNothing() {
    // given
    var nothing = new Binder(new MapConfigurationPropertySource());
    var expected =
        new SlackProperties(
            "https://slack.com/api/",
            "",
            "",
            Duration.ofSeconds(2),
            Duration.ofSeconds(5),
            Duration.ofSeconds(10),
            Duration.ofSeconds(5),
            Duration.ofSeconds(10),
            SECOND,
            Duration.ofSeconds(30));

    // when
    var bound = nothing.bindOrCreate("application.slack", SlackProperties.class);

    // then
    assertThat(bound).isEqualTo(expected).returns(false, SlackProperties::hasTokens);
  }

  @Test
  void shouldNotPrintTokens() {
    // given
    var properties =
        new SlackProperties(
            "url",
            "xapp-secret",
            "xoxb-secret",
            SECOND,
            SECOND,
            SECOND,
            SECOND,
            SECOND,
            SECOND,
            SECOND);

    // when
    var printed = properties.toString();

    // then
    assertThat(printed).isEqualTo("SlackProperties[apiUrl=url, hasTokens=true]");
  }
}
