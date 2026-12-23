package com.agentlab.platform.slack;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlackEscapingTest {

  @ParameterizedTest
  @CsvSource({
    "Hello <!channel>, Hello &lt;!channel&gt;",
    "<@U012AB3CD>, &lt;@U012AB3CD&gt;",
    "<https://example.com|link>, &lt;https://example.com|link&gt;",
    "R&D, R&amp;D",
    "&lt;!here&gt;, &amp;lt;!here&amp;gt;",
    "plain text, plain text"
  })
  void shouldShowCodesAsPlainCharacters(String text, String expected) {
    // when
    var escaped = SlackEscaping.escaped(text);

    // then
    assertThat(escaped).isEqualTo(expected);
  }
}
