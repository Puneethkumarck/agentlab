package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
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
  void shouldTellTheModelToFinishBeforeTheStepLimit() {
    // given
    anthropic.stubConversation(searches("one"), searches("two"), findsNothing("the refund"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the refund");
    assertThat(anthropic.messageRequests())
        .extracting(request -> request.get("messages").toString())
        .satisfiesExactly(
            first -> assertThat(first).doesNotContain("Step 1"),
            second -> assertThat(second).contains("Step 2 of 3. The run is nearly at its limit"),
            third ->
                assertThat(third)
                    .containsSubsequence(
                        "Step 2 of 3. ", "Step 3 of 3, the last one. Look nothing up any more"));
  }

  @Test
  void shouldPostTheAnswerGivenInTheLastStep() {
    // given
    anthropic.stubConversation(
        searches("one"), readsFile("README.md"), answers("It is a shop.", "It sells things.", 1));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).contains("It is a shop.");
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
