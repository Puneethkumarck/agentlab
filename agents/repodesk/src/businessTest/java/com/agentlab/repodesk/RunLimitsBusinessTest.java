package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {"repodesk.run.max-steps=3", "repodesk.run.token-budget=1000"})
class RunLimitsBusinessTest extends SlackBusinessTest {

  @Test
  void shouldAskForASmallerQuestionAtTheStepLimit(CapturedOutput output) {
    // given
    anthropic.stubConversation(
        searches("one"), searches("two"), searches("three"), searches("never sent"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
    assertThat(anthropic.messageRequests()).hasSize(3);
    assertThat(output.getAll()).contains("AGL-RPD-0006");
  }

  @Test
  void shouldAskForASmallerQuestionWhenTheTokensAreUsedUp(CapturedOutput output) {
    // given
    anthropic.stubConversation(withUsage(readsFile("README.md"), 900, 200));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
    assertThat(gitHub.calls()).isEmpty();
    assertThat(output.getAll()).contains("AGL-RPD-0007");
  }
}
