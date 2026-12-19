package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.test.wiremock.SharedWireMock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class ModelFailureBusinessTest extends SlackBusinessTest {

  private static final String PRIMARY = "claude-opus-5-5";
  private static final String FALLBACK = "claude-sonnet-5-5";

  @Test
  void shouldFinishOnTheFallbackModelWhenThePrimaryFailsInTheMiddle() {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(PRIMARY, readsFile("README.md"));
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(FALLBACK, answers("A shop.", "The README says so.", 1));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).startsWith("A shop.\n\nThe README says so.\n\n*Sources*");
    assertThat(anthropic.messageRequestsFor(FALLBACK))
        .singleElement()
        .satisfies(request ->
            assertThat(request.get("messages").toString()).contains("<tool_result name="));
    assertThat(anthropic.messageRequestsFor(PRIMARY)).hasSizeGreaterThan(2);
  }

  @Test
  void shouldNotAskTheFallbackModelAfterARefusal(CapturedOutput output) {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(PRIMARY, refusal());
    anthropic.stubConversationFor(FALLBACK, findsNothing("never asked"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(DECLINED);
    assertThat(anthropic.messageRequests()).hasSize(1);
    assertThat(output.getAll()).contains("AGL-RPD-0011");
  }

  @Test
  void shouldSayThatTheModelIsDownWhenBothFail() {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubFailureFor(PRIMARY, 503);
    anthropic.stubFailureFor(FALLBACK, 503);

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(MODEL_DOWN);
  }
}
