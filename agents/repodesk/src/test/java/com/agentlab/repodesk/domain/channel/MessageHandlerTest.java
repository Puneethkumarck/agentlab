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

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageHandlerTest {

  private static final String AGENT = "U9";
  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final MessageRef REPLY =
      new MessageRef("C1", "1766142000.000100", "1766141000.000001");
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final IncomingMessage ASKED =
      new IncomingMessage(MESSAGE, QUESTION, false, false, false, false);
  private static final SlackClientException REFUSED =
      SlackClientException.refused("auth.test", "invalid_auth");

  @Mock private SlackChannel channel;
  @Mock private Screener screener;
  @Mock private QuestionReplier replier;

  private MessageHandler handler;

  @BeforeEach
  void setUp() {
    handler = new MessageHandler(channel, Optional.of(screener), replier);
  }

  @Test
  void shouldReplyWhenTheDecisionIsToAnswer() {
    // given
    var run = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(ScreeningDecision.ANSWER);
    given(replier.reply(MESSAGE, QUESTION)).willReturn(run);

    // when
    var replied = handler.handle(ASKED);

    // then
    assertThat(replied).contains(run);
  }

  @ParameterizedTest
  @EnumSource(value = ScreeningDecision.class, names = "ANSWER", mode = EnumSource.Mode.EXCLUDE)
  void shouldStaySilentOnAnyOtherDecision(ScreeningDecision decision) {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(screener.screen(QUESTION)).willReturn(decision);

    // when
    var replied = handler.handle(ASKED);

    // then
    assertThat(replied).isEmpty();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldLeaveAMentionOfTheAgentToItsOwnEvent() {
    // given
    var question = Question.of(MentionMark.of(AGENT) + " where is the limit?", "U1");
    given(channel.agentId()).willReturn(AGENT);

    // when
    var replied =
        handler.handle(new IncomingMessage(MESSAGE, question, false, false, false, false));

    // then
    assertThat(replied).isEmpty();
    then(screener).shouldHaveNoInteractions();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotScreenWhileTheAgentsOwnIdIsUnknown() {
    // given
    willThrow(REFUSED).given(channel).agentId();

    // when/then
    assertThatThrownBy(() -> handler.handle(ASKED)).isSameAs(REFUSED);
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
    given(replier.reply(REPLY, inThread)).willReturn(run);

    // when
    var replied = handler.handle(new IncomingMessage(REPLY, QUESTION, false, false, false, false));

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
    assertThatThrownBy(() -> handler.handle(ASKED)).isSameAs(failure);
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldDoNothingWithoutAScreener() {
    // given
    var mentionsOnly = new MessageHandler(channel, Optional.empty(), replier);

    // when
    var replied = mentionsOnly.handle(ASKED);

    // then
    assertThat(replied).isEmpty();
    then(channel).shouldHaveNoInteractions();
    then(replier).shouldHaveNoInteractions();
  }
}
