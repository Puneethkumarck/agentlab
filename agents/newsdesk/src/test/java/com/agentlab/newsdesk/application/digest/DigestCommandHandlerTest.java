package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.domain.message.MessageStarter.COMMAND;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.message.RequestCounter;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DigestCommandHandlerTest {

  private static final LocalDate TODAY = LocalDate.parse("2026-02-12");
  private static final LocalDate DAY = LocalDate.parse("2026-02-10");
  private static final DigestMessageResult SENT =
      new DigestMessageResult.Tried(RunId.random(), new Posting.Sent("1.1", 1));

  private final ArrayList<String> replies = new ArrayList<>();

  @Mock private DigestMessageHandler messages;
  @Mock private RecentNewsDays recent;
  @Mock private RequestCounter requests;

  private DigestCommandHandler handler;

  @BeforeEach
  void atTheEndOfAUtcDay() {
    var clock = Clock.fixed(Instant.parse("2026-02-12T23:59:59Z"), ZoneOffset.UTC);
    handler =
        new DigestCommandHandler(
            messages, recent, requests, new NewsChannelProperties("C1", 20, 4), clock);
  }

  @Test
  void shouldTellNobodyWhenTheMessageWasSent() {
    // given
    given(requests.countUpTo(TODAY, 20)).willReturn(true);
    given(messages.post(DAY, COMMAND)).willReturn(SENT);

    // when
    handler.handle(DAY, replies::add);

    // then
    assertThat(replies).isEmpty();
  }

  @Test
  void shouldPostTheNewestDayWithoutADate() {
    // given
    given(requests.countUpTo(TODAY, 20)).willReturn(true);
    given(recent.newestReadyBefore(TODAY)).willReturn(Optional.of(DAY));
    given(messages.post(DAY, COMMAND)).willReturn(SENT);

    // when
    handler.handle(null, replies::add);

    // then
    assertThat(replies).isEmpty();
  }

  @Test
  void shouldStartNothingPastTheLimit() {
    // given
    given(requests.countUpTo(TODAY, 20)).willReturn(false);

    // when
    handler.handle(DAY, replies::add);

    // then
    assertThat(replies)
        .containsExactly(
            "The news desk takes 20 requests a day, and today's are used up. Ask again after"
                + " midnight UTC.");
    then(messages).shouldHaveNoInteractions();
  }

  @Test
  void shouldStartNothingWhenTheRequestCannotBeCounted() {
    // given
    given(requests.countUpTo(TODAY, 20)).willThrow(new IllegalStateException("database away"));

    // when
    handler.handle(DAY, replies::add);

    // then
    assertThat(replies)
        .containsExactly(
            "Something went wrong (AGL-NWS-0004), and no digest was posted. Ask again later.");
    then(messages).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "TIMEOUT | AGL-NWS-0008 | Ask again in a few minutes; it goes on from where it stopped.",
        "STEP_LIMIT | AGL-NWS-0006 | Ask again.",
        "BUDGET_EXHAUSTED | AGL-NWS-0007 | Ask again.",
        "GUARD_TRIPPED | AGL-NWS-0010 | Asking again will probably end the same way, so try"
            + " another day.",
        "MODEL_REFUSED | AGL-NWS-0011 | Asking again will probably end the same way, so try"
            + " another day."
      })
  void shouldAdviseByHowTheRunEnded(RunOutcome outcome, String code, String advice) {
    // given
    var run = new DigestRun.Stopped(RunId.random(), outcome);
    given(requests.countUpTo(TODAY, 20)).willReturn(true);
    given(messages.post(DAY, COMMAND)).willReturn(new DigestMessageResult.NoDigest(run));

    // when
    handler.handle(DAY, replies::add);

    // then
    assertThat(replies)
        .containsExactly(
            "The digest of 2026-02-10 could not be built (%s). %s".formatted(code, advice));
  }
}
