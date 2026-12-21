package com.agentlab.repodesk;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.refusal;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.findsNothing;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.test.github.StandInGitHub;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class GitHubFailureBusinessTest extends SlackBusinessTest {

  static Stream<Arguments> failures() {
    return Stream.of(
        arguments(
            (Runnable) () -> gitHub.failCalls(3),
            findsNothing("the purpose"),
            " What is missing: the purpose"),
        arguments(
            (Runnable)
                () ->
                    gitHub.refuseOnce(
                        StandInGitHub.READ, "GET https://api.github.com/x: 403 API rate limit"),
            findsNothing("the purpose"),
            " What is missing: the purpose"),
        arguments(
            (Runnable)
                () ->
                    gitHub.refuseOnce(
                        StandInGitHub.READ, "GET https://api.github.com/x: 401 Bad credentials []"),
            findsNothing("the purpose"),
            " What is missing: the purpose"),
        arguments(
            (Runnable)
                () ->
                    gitHub.refuseOnce(
                        StandInGitHub.READ, "GET https://api.github.com/x: 503 Unavailable []"),
            findsNothing("the purpose"),
            " What is missing: the purpose"),
        arguments(
            (Runnable) () -> gitHub.answerOnce(StandInGitHub.READ, "not JSON"),
            findsNothing("the purpose"),
            " What is missing: the purpose"),
        arguments((Runnable) () -> gitHub.failCalls(3), readsFile("README.md"), ""));
  }

  @ParameterizedTest
  @MethodSource("failures")
  void shouldSayThatGitHubCouldNotBeReadInsteadOfNotFound(
      Runnable fail, String lastReply, String missing, CapturedOutput output) {
    // given
    fail.run();
    anthropic.stubConversation(readsFile("README.md"), lastReply);

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(GITHUB_UNREAD + missing);
    assertThat(output.getAll()).contains("AGL-RPD-0203");
  }

  @Test
  void shouldPostAnAnswerThatRestsOnWhatWasRead() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GET https://api.github.com/x: 403 API rate limit");
    anthropic.stubConversation(
        searches("shop"), readsFile("README.md"), answers("A shop.", "The README says so.", 1));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).startsWith("A shop.");
  }

  @Test
  void shouldTellTheModelHowLongToLeaveALimitedTool() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GitHub API rate limit exceeded. Retry after 35s.");
    anthropic.stubConversation(
        searches("shop"), readsFile("README.md"), answers("A shop.", "The README says so.", 1));

    // when
    replyTo("What is this?");

    // then
    assertThat(toolResult(1))
        .contains("AGL-RPD-0110", "Retry after 35s", "Do not call this tool again before");
  }

  @Test
  void shouldSayNotFoundWhenOnlyAQueryWasRefused() {
    // given
    gitHub.refuseOnce(StandInGitHub.SEARCH, "GET https://api.github.com/x: 422 Validation Failed");
    anthropic.stubConversation(searches("shop"), findsNothing("the purpose"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo("I could not find this in acme/shop: the purpose");
  }

  @Test
  void shouldSayThatTheModelDeclinedAlsoWhenGitHubFailed() {
    // given
    gitHub.failCalls(3);
    anthropic.stubConversation(readsFile("README.md"), refusal());

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(DECLINED);
  }

  @Test
  void shouldSayThatAGuardStoppedItAlsoWhenGitHubFailed() {
    // given
    gitHub.failCalls(3);
    anthropic.stubConversation(readsFile("README.md"), findsNothing("jane.doe+news@example.co.uk"));

    // when
    var reply = replyTo("What is this?");

    // then
    assertThat(reply).isEqualTo(GUARDED);
  }
}
