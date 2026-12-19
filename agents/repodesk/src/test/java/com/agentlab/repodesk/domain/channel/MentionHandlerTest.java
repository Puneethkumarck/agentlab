package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MentionHandlerTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");

  @Mock private QuestionReplier replier;
  @InjectMocks private MentionHandler handler;

  static Stream<IncomingMessage> ignoredMentions() {
    return Stream.of(
        new IncomingMessage(MESSAGE, QUESTION, true, false, false, false),
        new IncomingMessage(MESSAGE, QUESTION, false, false, true, false),
        new IncomingMessage(MESSAGE, QUESTION, false, false, false, true));
  }

  @Test
  void shouldReplyToAMention() {
    // given
    var expected = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(replier.reply(MESSAGE, QUESTION)).willReturn(expected);

    // when
    var run = handler.handle(new IncomingMessage(MESSAGE, QUESTION, false, false, false, false));

    // then
    assertThat(run).contains(expected);
  }

  @ParameterizedTest
  @MethodSource("ignoredMentions")
  void shouldDoNothingForMentionsFromBotsEditsAndDirectMessages(IncomingMessage mention) {
    // when
    var run = handler.handle(mention);

    // then
    assertThat(run).isEmpty();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldAskForAQuestionWhenThereIsNone() {
    // given
    var empty = Question.of(MentionMark.of("U9") + " ", "U1");

    // when
    var run = handler.handle(new IncomingMessage(MESSAGE, empty, false, false, false, false));

    // then
    assertThat(run).isEmpty();
    then(replier).should().askForAQuestion(MESSAGE);
    then(replier).shouldHaveNoMoreInteractions();
  }
}
