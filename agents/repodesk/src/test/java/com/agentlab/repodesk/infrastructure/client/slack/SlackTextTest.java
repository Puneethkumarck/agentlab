package com.agentlab.repodesk.infrastructure.client.slack;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.channel.Reply;

import java.util.List;

import org.junit.jupiter.api.Test;

class SlackTextTest {

  @Test
  void shouldLayOutThePartsAndLinkTheSources() {
    // given
    var reply =
        new Reply(
            "Plain.",
            "Details.",
            null,
            List.of(
                new Source("", "https://github.com/acme/shop/tree/main"),
                new Source("a&b.md", "https://github.com/acme/shop/blob/1/a&b.md")),
            "Note.");

    // when
    var text = SlackText.of(reply);

    // then
    assertThat(text)
        .isEqualTo(
            """
            Plain.

            Details.

            *Sources*
            • <https://github.com/acme/shop/tree/main|/>
            • <https://github.com/acme/shop/blob/1/a&amp;b.md|a&amp;b.md>

            Note.\
            """);
  }

  @Test
  void shouldEscapeSlackSyntaxInWhatTheModelWrote() {
    // given
    var reply = new Reply("<!channel> a && b", "<https://evil.example|docs>", null, List.of(), "");

    // when
    var text = SlackText.of(reply);

    // then
    assertThat(text)
        .isEqualTo("&lt;!channel&gt; a &amp;&amp; b\n\n&lt;https://evil.example|docs&gt;");
  }
}
