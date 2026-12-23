package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.domain.message.MessageStarter.JOB;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.newsdesk.application.config.DailyDigestProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.clock.MovableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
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

  private final MovableClock clock = new MovableClock(Instant.parse("2026-02-12T07:00:00Z"));

  @Mock private DigestMessageHandler messages;
  @Mock private MessageRecordRepository records;
  @Mock private RecentNewsDays recent;
  @Mock private NewsChannel channel;

  private DailyDigestHandler handler;

  @BeforeEach
  void notBeforeSeven() {
    handler =
        new DailyDigestHandler(
            messages,
            records,
            recent,
            channel,
            new DailyDigestProperties(LocalTime.of(7, 0)),
            clock);
  }

  static Stream<RuntimeException> passingFailures() {
    var cause = new IllegalStateException("cause");
    return Stream.of(
        DigestStillRunningException.on(OLDER, cause),
        ModelUnavailableException.forRun(RunId.random(), cause));
  }

  @Test
  void shouldSendTheOldestReadyDayWithoutAMessage() {
    // given
    given(channel.isSetUp()).willReturn(true);
    given(recent.before(TODAY))
        .willReturn(List.of(TODAY.minusDays(4), TODAY.minusDays(3), OLDER, NEWER));
    given(records.isSent(TODAY.minusDays(4))).willReturn(true);
    given(records.isSent(TODAY.minusDays(3))).willReturn(false);
    given(recent.canBeAskedFor(TODAY.minusDays(3))).willReturn(false);
    given(recent.canBeAskedFor(OLDER)).willReturn(true);
    given(messages.post(OLDER, JOB))
        .willReturn(new DigestMessageResult.Tried(RunId.random(), new Posting.Sent("1.1", 1)));

    // when
    handler.sendNext();

    // then
    then(messages).should().post(OLDER, JOB);
    then(messages).shouldHaveNoMoreInteractions();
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

  @ParameterizedTest
  @MethodSource("passingFailures")
  void shouldLeaveTheDayForTheNextRun(RuntimeException failure) {
    // given
    given(channel.isSetUp()).willReturn(true);
    given(recent.before(TODAY)).willReturn(List.of(OLDER));
    given(recent.canBeAskedFor(OLDER)).willReturn(true);
    given(messages.post(OLDER, JOB)).willThrow(failure);

    // when/then
    assertThatCode(handler::sendNext).doesNotThrowAnyException();
  }

  @Test
  void shouldEndQuietlyWhenTheRunGaveNoDigest() {
    // given
    given(channel.isSetUp()).willReturn(true);
    given(recent.before(TODAY)).willReturn(List.of(OLDER));
    given(recent.canBeAskedFor(OLDER)).willReturn(true);
    given(messages.post(OLDER, JOB))
        .willReturn(
            new DigestMessageResult.NoDigest(
                new DigestRun.Stopped(RunId.random(), RunOutcome.TIMEOUT)));

    // when/then
    assertThatCode(handler::sendNext).doesNotThrowAnyException();
  }

  @Test
  void shouldSendNothingWhenEachDayWasSentOrIsNotReady() {
    // given
    given(channel.isSetUp()).willReturn(true);
    given(recent.before(TODAY)).willReturn(List.of(OLDER, NEWER));
    given(records.isSent(OLDER)).willReturn(true);
    given(records.isSent(NEWER)).willReturn(false);
    given(recent.canBeAskedFor(NEWER)).willReturn(false);

    // when
    handler.sendNext();

    // then
    then(messages).shouldHaveNoInteractions();
  }

  @Test
  void shouldStopAtADaySomebodyJustAskedFor() {
    // given
    given(channel.isSetUp()).willReturn(true);
    given(recent.before(TODAY)).willReturn(List.of(OLDER, NEWER));
    given(recent.canBeAskedFor(OLDER)).willReturn(true);
    given(messages.post(OLDER, JOB)).willReturn(new DigestMessageResult.SentBefore());

    // when
    handler.sendNext();

    // then
    then(messages).should().post(OLDER, JOB);
    then(messages).shouldHaveNoMoreInteractions();
  }
}
