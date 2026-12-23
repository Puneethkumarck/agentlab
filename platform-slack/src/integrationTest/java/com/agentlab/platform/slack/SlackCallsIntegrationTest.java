package com.agentlab.platform.slack;

import static com.agentlab.platform.slack.test.SlackPoster.POSTED;
import static com.agentlab.platform.slack.test.StandInSlack.POST_MESSAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.agentlab.platform.slack.test.SlackPoster;
import com.agentlab.platform.slack.test.StandInSlack;

import java.time.Duration;

import org.junit.jupiter.api.AutoClose;
import org.junit.jupiter.api.Test;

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
  void shouldSendAgainWhenSlackLimitsTheRate() {
    // given
    slack.limitOnce(POST_MESSAGE, 1);

    // when
    poster.postRetriedWhenNotTaken();

    // then
    assertThat(slack.actions()).containsExactly(POSTED);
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
}
