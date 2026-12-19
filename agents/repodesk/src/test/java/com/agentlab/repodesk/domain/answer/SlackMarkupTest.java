package com.agentlab.repodesk.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlackMarkupTest {

  @ParameterizedTest
  @CsvSource(
      delimiter = '~',
      value = {
        "<@U1> and <@U2|ben> ~ [U1] and [U2]",
        "in <#C0123ABCD|deploys> ~ in #deploys",
        "in <#C0123ABCD> ~ in #channel",
        "in <#C0123ABCD|> ~ in #channel",
        "<!subteam^S0456|@backend> why? ~ @backend why?",
        "<!subteam^S0456> why? ~ @group why?",
        "<!here> why? ~ @here why?",
        "<https://acme.test/a|docs> ~ docs (https://acme.test/a)",
        "<https://acme.test/a> ~ https://acme.test/a",
        "a &lt; b &amp;&amp; c &gt; d ~ a < b && c > d",
        "a <script> here ~ a <script> here",
        "<mailto:a@acme.test|a> ~ a (mailto:a@acme.test)",
        "&amp;lt;b&amp;gt; ~ &lt;b&gt;"
      })
  void shouldReadSlackTextWithoutItsIds(String text, String expected) {
    // when
    var plain = SlackMarkup.plain(text, id -> "[" + id + "]");

    // then
    assertThat(plain).isEqualTo(expected);
  }
}
