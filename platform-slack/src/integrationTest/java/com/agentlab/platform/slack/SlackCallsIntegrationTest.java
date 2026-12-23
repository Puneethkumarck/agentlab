package com.agentlab.platform.slack;

import static com.agentlab.platform.slack.test.SlackPoster.POSTED;
import static com.agentlab.platform.slack.test.StandInSlack.POST_MESSAGE;
import static com.agentlab.platform.slack.test.StandInSlack.PRIVATE_REPLY;
import static com.agentlab.platform.slack.test.StandInSlack.UPLOAD;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.agentlab.platform.slack.test.SlackAction;
import com.agentlab.platform.slack.test.SlackPoster;
import com.agentlab.platform.slack.test.StandInSlack;

import java.time.Duration;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlackCallsIntegrationTest {

  @AutoClose private final StandInSlack slack = StandInSlack.start();
  @AutoClose private final SlackPoster poster = SlackPoster.to(slack);

  @Test
  void shouldNotRepeatACallThatSlackRefuses() {
    // given
    slack.refuseOnce(POST_MESSAGE, "channel_not_found");

    // when
    var refused = catchThrowableOfType(SlackRefusedException.class, poster::postRetried);

    // then
    assertThat(refused)
        .hasMessage("Slack refused chat.postMessage: channel_not_found")
        .returns(true, SlackRefusedException::isSaidBySlack)
        .returns("channel_not_found", SlackRefusedException::reason);
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldRepeatAfterAnyPassingFailureWhenAsked() {
    // given
    slack.failTimes(POST_MESSAGE, 500, 2);

    // when
    poster.postRetried();

    // then
    assertThat(slack.actions()).containsExactly(POSTED);
  }

  @Test
  void shouldNotSendAgainWhenSlackMayHaveTakenIt() {
    // given
    slack.failOnce(POST_MESSAGE, 500);

    // when
    var failure =
        catchThrowableOfType(SlackUnavailableException.class, poster::postRetriedWhenNotTaken);

    // then
    assertThat(failure)
        .hasMessage("Slack is unavailable for chat.postMessage: HTTP 500")
        .returns(false, SlackUnavailableException::isNotTaken);
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldSendOnceWhenTheAnswerIsLost() {
    // given
    slack.loseAnswerOnce(POST_MESSAGE);

    // when
    var failure =
        catchThrowableOfType(SlackUnavailableException.class, poster::postRetriedWhenNotTaken);

    // then
    assertThat(failure).returns(false, SlackUnavailableException::isNotTaken);
    assertThat(slack.actions()).containsExactly(POSTED);
  }

  @Test
  void shouldWaitAsLongAsSlackAsksAndSendAgain() {
    // given
    slack.limitOnce(POST_MESSAGE, 1);
    var before = System.nanoTime();

    // when
    poster.postRetriedWhenNotTaken();

    // then
    assertThat(Duration.ofNanos(System.nanoTime() - before)).isGreaterThan(Duration.ofSeconds(1));
    assertThat(slack.actions()).containsExactly(POSTED);
  }

  @Test
  void shouldGiveUpAfterTheThirdLimit() {
    // given
    slack.refuseTimes(POST_MESSAGE, "ratelimited", 3);

    // when
    var limited =
        catchThrowableOfType(SlackUnavailableException.class, poster::postRetriedWhenNotTaken);

    // then
    assertThat(limited).hasMessage("Slack is unavailable for chat.postMessage: ratelimited");
    slack.awaitUsed();
    assertThat(slack.actions()).isEmpty();
  }

  @ParameterizedTest
  @CsvSource({"429, true", "500, false"})
  void shouldReportAnUploadThatFailsForAPassingReason(int status, boolean notTaken) {
    // given
    slack.failOnce(UPLOAD, status);

    // when
    var failure = catchThrowableOfType(SlackUnavailableException.class, poster::upload);

    // then
    assertThat(failure)
        .hasMessage("Slack is unavailable for the upload: HTTP " + status)
        .returns(notTaken, SlackUnavailableException::isNotTaken);
  }

  @Test
  void shouldReportAnUploadThatSlackRefuses() {
    // given
    slack.failOnce(UPLOAD, 413);

    // when
    var refused = catchThrowableOfType(SlackRefusedException.class, poster::upload);

    // then
    assertThat(refused)
        .hasMessage("Slack refused the upload: HTTP 413")
        .returns(false, SlackRefusedException::isSaidBySlack);
  }

  @Test
  void shouldSendAgainWhenSlackNamesTheLimitInItsAnswer() {
    // given
    slack.refuseTimes(POST_MESSAGE, "ratelimited", 2);

    // when
    poster.postRetriedWhenNotTaken();

    // then
    assertThat(slack.actions()).containsExactly(POSTED);
  }

  @Test
  void shouldCarryTheWaitSlackAsksFor() {
    // given
    slack.limitOnce(POST_MESSAGE, 7);

    // when
    var limited = catchThrowableOfType(SlackUnavailableException.class, poster::postOnce);

    // then
    assertThat(limited).returns(true, SlackUnavailableException::isNotTaken);
    assertThat(limited.retryAfter()).contains(Duration.ofSeconds(7));
  }

  @Test
  void shouldFailAtOnceWhenSlackAsksForALongerWaitThanAllowed() {
    // given
    slack.limitOnce(POST_MESSAGE, 60);

    // when
    var limited =
        catchThrowableOfType(SlackUnavailableException.class, poster::postRetriedWhenNotTaken);

    // then
    assertThat(limited.retryAfter()).contains(Duration.ofSeconds(60));
    assertThat(slack.actions()).isEmpty();
  }

  @Test
  void shouldReplyPrivatelyAlsoAfterALimit() {
    // given
    slack.limitOnce(PRIVATE_REPLY, 0);

    // when
    poster.replyPrivately();

    // then
    assertThat(slack.actions()).containsExactly(SlackAction.told("Not today"));
  }

  @ParameterizedTest
  @CsvSource({
    "404, Slack refused the private reply: HTTP 404",
    "500, Slack is unavailable for the private reply: HTTP 500"
  })
  void shouldNotReplyPrivatelyAgainAfterAnyOtherFailure(int status, String message) {
    // given
    slack.failOnce(PRIVATE_REPLY, status);

    // when/then
    assertThatThrownBy(poster::replyPrivately).hasMessage(message);
    assertThat(slack.actions()).isEmpty();
  }
}
