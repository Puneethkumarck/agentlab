package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerEngine;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestionReplierTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final AnswerRun NOT_FOUND = new AnswerRun.NotFound(RunId.random(), "the limit");
  private static final Reply NOT_FOUND_REPLY =
      Reply.of("I could not find this in acme/shop: the limit");
  private static final SlackClientException REFUSED =
      SlackClientException.refused("chat.postMessage", "is_archived");
  private static final IllegalStateException BROKEN = new IllegalStateException("broken");

  @Mock private SlackChannel channel;
  @Mock private AnswerEngine engine;

  private QuestionReplier replier;

  @BeforeEach
  void setUp() {
    var writer = new ReplyWriter(new RepositoryName("acme", "shop"), new OldPlans("plans/old"));
    replier = new QuestionReplier(channel, engine, writer);
  }

  @Test
  void shouldShowWorkingThenAnswerThenClearIt() {
    // given
    given(engine.answer(QUESTION)).willReturn(NOT_FOUND);

    // when
    var run = replier.reply(MESSAGE, QUESTION);

    // then
    assertThat(run).isEqualTo(NOT_FOUND);
    var order = inOrder(channel, engine);
    then(channel).should(order).showWorking(MESSAGE);
    then(engine).should(order).answer(QUESTION);
    then(channel).should(order).reply(MESSAGE, NOT_FOUND_REPLY);
    then(channel).should(order).clearWorking(MESSAGE);
  }

  @Test
  void shouldReplyWhenReactionFails() {
    // given
    given(engine.answer(QUESTION)).willReturn(NOT_FOUND);
    willThrow(REFUSED).given(channel).showWorking(MESSAGE);

    // when
    var run = replier.reply(MESSAGE, QUESTION);

    // then
    assertThat(run).isEqualTo(NOT_FOUND);
    then(channel).should().reply(MESSAGE, NOT_FOUND_REPLY);
  }

  @Test
  void shouldKeepWorkingMarkWhenReplyFails() {
    // given
    given(engine.answer(QUESTION)).willReturn(NOT_FOUND);
    willThrow(REFUSED).given(channel).reply(MESSAGE, NOT_FOUND_REPLY);

    // when/then
    assertThatThrownBy(() -> replier.reply(MESSAGE, QUESTION)).isSameAs(REFUSED);
    then(channel).should().showWorking(MESSAGE);
    then(channel).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldReplyAndClearWorkingWhenTheRunFails() {
    // given
    given(engine.answer(QUESTION)).willThrow(BROKEN);

    // when/then
    assertThatThrownBy(() -> replier.reply(MESSAGE, QUESTION)).isSameAs(BROKEN);
    then(channel).should().reply(MESSAGE, Reply.of(ReplyWriter.BROKEN));
    then(channel).should().clearWorking(MESSAGE);
  }

  @Test
  void shouldKeepTheFirstFailureWhenTheReplyFailsToo() {
    // given
    given(engine.answer(QUESTION)).willThrow(BROKEN);
    willThrow(REFUSED).given(channel).reply(MESSAGE, Reply.of(ReplyWriter.BROKEN));

    // when/then
    assertThatThrownBy(() -> replier.reply(MESSAGE, QUESTION))
        .isSameAs(BROKEN)
        .hasSuppressedException(REFUSED);
  }

  @Test
  void shouldAnswerAReplyWithTheMessagesBeforeIt() {
    // given
    var reply = new MessageRef("C1", "1766142000.000100", "1766141000.000001");
    var earlier =
        new SlackThread("U9", List.of(new ThreadMessage(Writer.person("U2"), "The limit is 40.")));
    given(channel.threadBefore(reply)).willReturn(earlier);
    given(engine.answer(new Question("Where is the limit?", "U1", earlier))).willReturn(NOT_FOUND);

    // when
    var run = replier.reply(reply, QUESTION);

    // then
    assertThat(run).isEqualTo(NOT_FOUND);
  }

  @Test
  void shouldReplyWithoutARunWhenTheThreadCannotBeRead() {
    // given
    var reply = new MessageRef("C1", "1766142000.000100", "1766141000.000001");
    willThrow(REFUSED).given(channel).threadBefore(reply);

    // when/then
    assertThatThrownBy(() -> replier.reply(reply, QUESTION)).isSameAs(REFUSED);
    then(channel).should().reply(reply, Reply.of(ReplyWriter.THREAD_UNREAD));
    then(channel).should().clearWorking(reply);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldAskForAQuestionWithoutARun() {
    // when
    replier.askForAQuestion(MESSAGE);

    // then
    var order = inOrder(channel);
    then(channel).should(order).showWorking(MESSAGE);
    then(channel)
        .should(order)
        .reply(MESSAGE, Reply.of("Ask me something about the code or the docs of acme/shop."));
    then(channel).should(order).clearWorking(MESSAGE);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotReadAThreadThatWasReadBefore() {
    // given
    var reply = new MessageRef("C1", "1766142000.000100", "1766141000.000001");
    var asked = QUESTION.inThread(new SlackThread("U9", List.of()));
    given(engine.answer(asked)).willReturn(NOT_FOUND);

    // when
    var run = replier.reply(reply, asked);

    // then
    assertThat(run).isEqualTo(NOT_FOUND);
    then(channel).should(never()).threadBefore(reply);
  }

  @Test
  void shouldReadAndAnswerAnOfferedMessage() {
    // given
    given(channel.question(MESSAGE)).willReturn(Optional.of(QUESTION));
    given(engine.answer(QUESTION)).willReturn(NOT_FOUND);

    // when
    var run = replier.replyToOffered(MESSAGE);

    // then
    assertThat(run).contains(NOT_FOUND);
    var order = inOrder(channel);
    then(channel).should(order).showWorking(MESSAGE);
    then(channel).should(order).question(MESSAGE);
    then(channel).should(order).reply(MESSAGE, NOT_FOUND_REPLY);
    then(channel).should(order).clearWorking(MESSAGE);
  }

  @Test
  void shouldNotReplyToAnOfferedMessageThatIsGone() {
    // given
    given(channel.question(MESSAGE)).willReturn(Optional.empty());

    // when
    var run = replier.replyToOffered(MESSAGE);

    // then
    assertThat(run).isEmpty();
    then(channel).should().clearWorking(MESSAGE);
    then(channel).should(never()).reply(MESSAGE, NOT_FOUND_REPLY);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldReplyWhyWhenAnOfferedMessageCannotBeRead() {
    // given
    willThrow(REFUSED).given(channel).question(MESSAGE);

    // when/then
    assertThatThrownBy(() -> replier.replyToOffered(MESSAGE)).isSameAs(REFUSED);
    then(channel).should().reply(MESSAGE, Reply.of(ReplyWriter.THREAD_UNREAD));
    then(channel).should().clearWorking(MESSAGE);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotReplyToAnOfferedMessageLeftWithoutAQuestion() {
    // given
    given(channel.question(MESSAGE)).willReturn(Optional.of(Question.of(" ", "U1")));

    // when
    var run = replier.replyToOffered(MESSAGE);

    // then
    assertThat(run).isEmpty();
    then(channel).should().clearWorking(MESSAGE);
    then(engine).shouldHaveNoInteractions();
  }
}
