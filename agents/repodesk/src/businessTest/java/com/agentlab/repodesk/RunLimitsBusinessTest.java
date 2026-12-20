package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.withUsage;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.github.StandInGitHub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.TestPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = {"repodesk.run.max-steps=4", "repodesk.run.token-budget=1000"})
class RunLimitsBusinessTest extends SlackBusinessTest {

  @Test
  void shouldAskForASmallerQuestionAtTheStepLimit(CapturedOutput output) {
    // given
    anthropic.stubConversation(
        searches("one"),
        searches("two"),
        searches("three"),
        searches("four"),
        searches("never sent"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
    assertThat(anthropic.messageRequests()).hasSize(4);
    assertThat(output.getAll()).contains("AGL-RPD-0006");
  }

  @Test
  void shouldAskForASmallerQuestionAlsoWhenGitHubRefusedASearch() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GitHub API rate limit exceeded. Retry after 35s.");
    anthropic.stubConversation(
        readsFile("README.md"), searches("one"), searches("two"), searches("three"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
  }

  @Test
  void shouldAskForASmallerQuestionWhenTheTokensRunOutAfterARefusedSearch() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GitHub API rate limit exceeded. Retry after 35s.");
    anthropic.stubConversation(
        withUsage(readsFile("README.md"), 200, 50),
        withUsage(searches("one"), 200, 50),
        withUsage(searches("two"), 900, 50));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(LIMIT_REACHED);
  }

  @Test
  void shouldNotBlameGitHubWhenTheModelWasToldToFinish() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GitHub API rate limit exceeded. Retry after 35s.");
    anthropic.stubConversation(readsFile("README.md"), searches("one"), findsNothing("the refund"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the refund");
  }

  @Test
  void shouldSayThatGitHubCouldNotBeReadWhenNothingWasRead() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GET https://api.github.com/x: 401 Bad credentials []");
    anthropic.stubConversation(
        searches("one"), searches("two"), searches("three"), searches("four"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(GITHUB_UNREAD);
  }

  @Test
  void shouldTellTheModelToFinishBeforeTheStepLimit() {
    // given
    anthropic.stubConversation(
        searches("one"), searches("two"), searches("three"), findsNothing("the refund"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the refund");
    assertThat(anthropic.messageRequests())
        .extracting(request -> request.get("messages").toString())
        .satisfiesExactly(
            first -> assertThat(first).doesNotContain("Step 1"),
            second -> assertThat(second).contains("Step 2 of 4. The run is nearly at its limit"),
            third -> assertThat(third).contains("Step 3 of 4. Look nothing up any more"),
            fourth ->
                assertThat(fourth)
                    .containsSubsequence(
                        "Step 2 of 4. ",
                        "Step 3 of 4. ",
                        "Step 4 of 4, the last one. Look nothing up any more"));
  }

  @Test
  void shouldPostTheAnswerGivenInTheLastStep() {
    // given
    anthropic.stubConversation(
        searches("one"),
        searches("two"),
        readsFile("README.md"),
        answers("It is a shop.", "It sells things.", 1));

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
