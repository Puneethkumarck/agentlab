package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MentionHandlerTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Delivery MENTION =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");

  @Mock private QuestionReplier replier;
  @InjectMocks private MentionHandler handler;

  @Test
  void shouldReplyToAMention() {
    // given
    var expected = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(replier.reply(MENTION, QUESTION)).willReturn(expected);

    // when
    var run = handler.handle(MENTION, QUESTION);

    // then
    assertThat(run).contains(expected);
  }

  @Test
  void shouldAskForAQuestionWhenThereIsNone() {
    // given
    var empty = Question.of(MentionMark.of("U9") + " ", "U1");

    // when
    var run = handler.handle(MENTION, empty);

    // then
    assertThat(run).isEmpty();
    then(replier).should().askForAQuestion(MENTION);
    then(replier).shouldHaveNoMoreInteractions();
  }
}
