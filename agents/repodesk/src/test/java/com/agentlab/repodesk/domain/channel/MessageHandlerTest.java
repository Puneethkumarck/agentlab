package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.exceptions.ScreeningFailedException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.spending.DailyCap;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageHandlerTest {

  private static final String AGENT = "U9";
  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final MessageRef REPLY =
      new MessageRef("C1", "1766142000.000100", "1766141000.000001");
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final Delivery ASKED =
      new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.RECEIVED);
  private static final Delivery ASKED_IN_THREAD =
      new Delivery(REPLY, DeliveryKind.MESSAGE, DeliveryStatus.RECEIVED);
  private static final SlackClientException REFUSED =
      SlackClientException.refused("auth.test", "invalid_auth");

  @Mock private SlackChannel channel;
  @Mock private Screener screener;
  @Mock private QuestionReplier replier;
  @Mock private OfferHandler offers;
  @Mock private DeliveryRecorder recorder;
  @Mock private DailyCap cap;
  @Mock private CapNotice notice;

  private MessageHandler handler;

  @BeforeEach
  void setUp() {
    handler = new MessageHandler(channel, replier, offers, recorder, cap, notice, screener);
  }

  @Test
  void shouldReplyWhenTheDecisionIsToAnswer() {
    // given
    var run = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(ScreeningDecision.ANSWER);
    given(replier.reply(ASKED, QUESTION)).willReturn(run);

    // when
    var replied = handler.handle(ASKED, QUESTION);

    // then
    assertThat(replied).contains(run);
  }

  @Test
  void shouldStaySilentWhenTheDecisionIsToIgnore() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(ScreeningDecision.IGNORE);

    // when
    var replied = handler.handle(ASKED, QUESTION);

    // then
    assertThat(replied).isEmpty();
    then(recorder).should().finish(ASKED, DeliveryEnd.ignored());
    then(replier).shouldHaveNoInteractions();
    then(offers).shouldHaveNoInteractions();
  }

  @Test
  void shouldOfferWhenTheDecisionIsToOffer() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(ScreeningDecision.OFFER);

    // when
    var replied = handler.handle(ASKED, QUESTION);

    // then
    assertThat(replied).isEmpty();
    then(offers).should().offer(ASKED);
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldLeaveAMentionOfTheAgentToItsOwnEvent() {
    // given
    var question = Question.of(MentionMark.of(AGENT) + " where is the limit?", "U1");
    given(channel.agentId()).willReturn(AGENT);

    // when
    var replied = handler.handle(ASKED, question);

    // then
    assertThat(replied).isEmpty();
    then(recorder).should().finish(ASKED, DeliveryEnd.ignored());
    then(screener).shouldHaveNoInteractions();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotScreenWhileTheAgentsOwnIdIsUnknown() {
    // given
    willThrow(REFUSED).given(channel).agentId();

    // when/then
    assertThatThrownBy(() -> handler.handle(ASKED, QUESTION)).isSameAs(REFUSED);
    then(screener).shouldHaveNoInteractions();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldScreenAndAnswerAReplyWithTheMessagesBeforeIt() {
    // given
    var earlier =
        new SlackThread(AGENT, List.of(new ThreadMessage(Writer.person("U2"), "It is 40.")));
    var inThread = QUESTION.inThread(earlier);
    var run = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(channel.agentId()).willReturn(AGENT);
    given(channel.threadBefore(REPLY)).willReturn(earlier);
    given(screener.screen(inThread)).willReturn(ScreeningDecision.ANSWER);
    given(replier.reply(ASKED_IN_THREAD, inThread)).willReturn(run);

    // when
    var replied = handler.handle(ASKED_IN_THREAD, QUESTION);

    // then
    assertThat(replied).contains(run);
  }

  @Test
  void shouldStaySilentWhenScreeningFails() {
    // given
    var failure = ScreeningFailedException.of(RunId.random(), new IllegalStateException("away"));
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willThrow(failure);

    // when/then
    assertThatThrownBy(() -> handler.handle(ASKED, QUESTION)).isSameAs(failure);
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldDoNothingWithoutAScreener() {
    // given
    var mentionsOnly = new MessageHandler(channel, replier, offers, recorder, cap, notice, null);

    // when
    var replied = mentionsOnly.handle(ASKED, QUESTION);

    // then
    assertThat(replied).isEmpty();
    then(recorder).should().finish(ASKED, DeliveryEnd.ignored());
    then(channel).shouldHaveNoInteractions();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldNeitherScreenNorTellWhenTheCapIsReached() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(LocalDate.EPOCH));

    // when
    var replied = handler.handle(ASKED, QUESTION);

    // then
    assertThat(replied).isEmpty();
    then(recorder).should().finish(ASKED, DeliveryEnd.ignored());
    then(screener).shouldHaveNoInteractions();
    then(notice).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotAnswerWhenTheScreeningReachedTheCap() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(ScreeningDecision.ANSWER);
    given(notice.holdsBack(ASKED)).willReturn(true);

    // when
    var replied = handler.handle(ASKED, QUESTION);

    // then
    assertThat(replied).isEmpty();
    then(replier).shouldHaveNoInteractions();
  }
}
