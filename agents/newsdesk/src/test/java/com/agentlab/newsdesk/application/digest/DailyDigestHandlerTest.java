package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.domain.message.MessageStarter.JOB;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import com.agentlab.newsdesk.application.config.DailyDigestProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.exceptions.CorpusUnreadableException;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.message.DailyAttempts;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.GapReason;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.clock.MovableClock;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DailyDigestHandlerTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-02-12");
  private static final LocalDate OLDER = TODAY.minusDays(2);
  private static final LocalDate NEWER = TODAY.minusDays(1);
  private static final NewsDayState READY =
      new NewsDayState.Complete(new NewsDay(OLDER, List.of()));
  private static final int MAX_ATTEMPTS = 5;
  private static final Posting REFUSED = new Posting.Refused("not_in_channel", 1);
  private static final CorpusUnreadableException UNREADABLE =
      CorpusUnreadableException.emptyManifest(Path.of("manifest.txt"));

  private final MovableClock clock = new MovableClock(Instant.parse("2026-02-12T07:00:00Z"));

  @Mock private DigestMessageHandler messages;
  @Mock private MessageRecordRepository records;
  @Mock private DailyAttempts attempts;
  @Mock private RecentNewsDays recent;
  @Mock private NewsDayProvider newsDays;
  @Mock private NewsChannel channel;

  private DailyDigestHandler handler;

  @BeforeEach
  void notBeforeSeven() {
    handler =
        new DailyDigestHandler(
            messages,
            records,
            attempts,
            recent,
            newsDays,
            channel,
            new DailyDigestProperties(LocalTime.of(7, 0), MAX_ATTEMPTS),
            clock);
  }

  @Test
  void shouldDoNothingBeforeTheTimeOfDay() {
    // given
    given(channel.isSetUp()).willReturn(true);
    clock.advance(Duration.ofSeconds(-1));

    // when
    handler.sendNext();

    // then
    then(messages).shouldHaveNoInteractions();
    then(recent).shouldHaveNoInteractions();
  }

  @Test
  void shouldDoNothingWithoutSlack() {
    // given
    given(channel.isSetUp()).willReturn(false);

    // when
    handler.sendNext();

    // then
    then(messages).shouldHaveNoInteractions();
    then(recent).shouldHaveNoInteractions();
  }

  @Nested
  class WhenTwoDaysAreRecent {

    @BeforeEach
    void bothAreReady() {
      given(channel.isSetUp()).willReturn(true);
      given(recent.before(TODAY)).willReturn(List.of(OLDER, NEWER));
    }

    static Stream<RuntimeException> noAttempt() {
      return Stream.of(
          DigestStillRunningException.on(OLDER, new IllegalStateException("cause")),
          NewsDayNotCapturedException.on(OLDER),
          NewsDayNotReadyException.on(OLDER),
          NewsDayTooManyGapsException.on(OLDER, List.of("tollgate")),
          UNREADABLE);
    }

    static Stream<RuntimeException> failedAttempt() {
      var cause = new IllegalStateException("cause");
      return Stream.of(ModelUnavailableException.forRun(RunId.random(), cause), cause);
    }

    static Stream<DigestMessageResult> failedResult() {
      return Stream.of(
          new DigestMessageResult.Tried(RunId.random(), REFUSED),
          new DigestMessageResult.NoDigest(
              new DigestRun.Stopped(RunId.random(), RunOutcome.TIMEOUT)));
    }

    static Stream<DigestMessageResult> settledResult() {
      return Stream.of(
          new DigestMessageResult.SentBefore(),
          new DigestMessageResult.Tried(RunId.random(), new Posting.Sent("1.1", 1)),
          new DigestMessageResult.Tried(RunId.random(), new Posting.Unknown("timeout", 1)));
    }

    @ParameterizedTest
    @MethodSource("settledResult")
    void shouldSendTheOlderDayOnlyAndCountNothing(DigestMessageResult result) {
      // given
      given(newsDays.newsDay(OLDER)).willReturn(READY);
      given(messages.post(OLDER, JOB)).willReturn(result);

      // when
      handler.sendNext();

      // then
      then(messages).should().post(OLDER, JOB);
      then(messages).shouldHaveNoMoreInteractions();
      then(attempts).should(never()).count(OLDER);
    }

    @Test
    void shouldPassOverDaysThatWereSentOrGivenUp() {
      // given
      given(records.isSent(OLDER)).willReturn(true);
      given(records.isSent(NEWER)).willReturn(false);
      given(attempts.of(NEWER)).willReturn(MAX_ATTEMPTS);

      // when
      handler.sendNext();

      // then
      then(messages).shouldHaveNoInteractions();
      then(newsDays).shouldHaveNoInteractions();
    }

    @Test
    void shouldPassOverADayThatIsNotReady() {
      // given
      given(newsDays.newsDay(OLDER)).willReturn(new NewsDayState.NotReady(OLDER, List.of()));
      given(newsDays.newsDay(NEWER)).willReturn(new NewsDayState.NotCaptured(NEWER));

      // when
      handler.sendNext();

      // then
      then(messages).shouldHaveNoInteractions();
      then(attempts).should(never()).count(OLDER);
    }

    @Test
    void shouldPassOverADayThatCannotBeRead() {
      // given
      given(newsDays.newsDay(OLDER)).willThrow(UNREADABLE);
      given(newsDays.newsDay(NEWER))
          .willReturn(new NewsDayState.Complete(new NewsDay(NEWER, List.of())));
      given(messages.post(NEWER, JOB)).willReturn(new DigestMessageResult.SentBefore());

      // when
      handler.sendNext();

      // then
      then(messages).should().post(NEWER, JOB);
      then(attempts).should(never()).count(OLDER);
    }

    @ParameterizedTest
    @MethodSource("noAttempt")
    void shouldNotCountARunThatDidNotStart(RuntimeException refusal) {
      // given
      given(newsDays.newsDay(OLDER)).willReturn(READY);
      given(messages.post(OLDER, JOB)).willThrow(refusal);

      // when
      handler.sendNext();

      // then
      then(attempts).should(never()).count(OLDER);
    }

    @ParameterizedTest
    @MethodSource("failedAttempt")
    void shouldCountARunThatFailed(RuntimeException failure) {
      // given
      given(newsDays.newsDay(OLDER)).willReturn(READY);
      given(messages.post(OLDER, JOB)).willThrow(failure);

      // when
      handler.sendNext();

      // then
      then(attempts).should().count(OLDER);
      then(messages).should(never()).postLine(new DigestMessage.GivenUp(OLDER), JOB);
    }

    @ParameterizedTest
    @MethodSource("failedResult")
    void shouldSayOnceThatItGivesUp(DigestMessageResult result) {
      // given
      given(newsDays.newsDay(OLDER)).willReturn(READY);
      given(messages.post(OLDER, JOB)).willReturn(result);
      given(attempts.count(OLDER)).willReturn(MAX_ATTEMPTS);

      // when
      handler.sendNext();

      // then
      then(messages).should().postLine(new DigestMessage.GivenUp(OLDER), JOB);
    }

    @Test
    void shouldTryTheLineAboutTooManyGapsOnceMoreWhenItGivesUp() {
      // given
      var gaps = List.of(new FeedGap("tollgate", GapReason.values()[0]));
      var line = new DigestMessage.TooManyGaps(OLDER, List.of("tollgate"));
      given(newsDays.newsDay(OLDER)).willReturn(new NewsDayState.TooManyGaps(OLDER, gaps));
      given(messages.postLine(line, JOB)).willReturn(new DigestMessageResult.Tried(null, REFUSED));
      given(attempts.count(OLDER)).willReturn(MAX_ATTEMPTS);

      // when
      handler.sendNext();

      // then
      then(messages).should(times(2)).postLine(line, JOB);
      then(messages).shouldHaveNoMoreInteractions();
    }
  }
}
