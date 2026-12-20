package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PickUpHandlerTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Delivery WORKING =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.WORKING);
  private static final Delivery UNSCREENED =
      new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.RECEIVED);
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final AnswerRun RUN = new AnswerRun.NotFound(RunId.random(), "the limit");
  private static final String RECORDED = "1766142010.000001";
  private static final String UNRECORDED = "1766142020.000002";

  @Mock private DeliveryRepository deliveries;
  @Mock private DeliveryHandler handler;
  @Mock private SlackChannel channel;
  @Mock private DeliveryRecorder recorder;
  @Mock private QuestionReplier replier;
  @InjectMocks private PickUpHandler pickUps;

  @Test
  void shouldTakeAReplyThatNoRowHoldsForItsOwn() {
    // given
    var own = List.of(RECORDED, UNRECORDED);
    given(channel.ownRepliesAfter(MESSAGE)).willReturn(own);
    given(deliveries.recordedReplies("C1", own)).willReturn(Set.of(RECORDED));

    // when
    var answered = pickUps.isAlreadyAnswered(WORKING);

    // then
    assertThat(answered).isTrue();
    then(deliveries).should().finish(WORKING, DeliveryEnd.replied(UNRECORDED));
    then(replier).should().showDone(MESSAGE);
  }

  @Test
  void shouldNotTakeTheReplyToAnotherQuestion() {
    // given
    var own = List.of(RECORDED);
    given(channel.ownRepliesAfter(MESSAGE)).willReturn(own);
    given(deliveries.recordedReplies("C1", own)).willReturn(Set.of(RECORDED));

    // when
    var answered = pickUps.isAlreadyAnswered(WORKING);

    // then
    assertThat(answered).isFalse();
    then(deliveries).shouldHaveNoMoreInteractions();
    then(replier).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @CsvSource({"MENTION, RECEIVED", "MENTION, WORKING", "MESSAGE, RECEIVED"})
  void shouldHandleAMentionAndAnUnscreenedMessageAsNew(DeliveryKind kind, DeliveryStatus status) {
    // given
    var delivery = new Delivery(MESSAGE, kind, status);
    given(channel.question(MESSAGE)).willReturn(Optional.of(QUESTION));
    given(handler.handle(delivery, QUESTION)).willReturn(Optional.of(RUN));

    // when
    var run = pickUps.resume(delivery);

    // then
    assertThat(run).contains(RUN);
  }

  @Test
  void shouldAnswerAMessageInProgressWithoutScreeningItAgain() {
    // given
    var delivery = new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.WORKING);
    given(channel.question(MESSAGE)).willReturn(Optional.of(QUESTION));
    given(handler.answer(delivery, QUESTION)).willReturn(Optional.of(RUN));

    // when
    var run = pickUps.resume(delivery);

    // then
    assertThat(run).contains(RUN);
  }

  @Test
  void shouldLeaveAQuestionWhoseThreadItCannotReadForTheNextStart() {
    // given
    var reply = new MessageRef("C1", "1766142000.000100", "1766141000.000001");
    var refused = SlackClientException.refused("conversations.replies", "missing_scope");
    given(channel.question(reply)).willReturn(Optional.of(QUESTION));
    given(channel.threadBefore(reply)).willThrow(refused);

    // when/then
    assertThatThrownBy(
            () -> pickUps.resume(new Delivery(reply, DeliveryKind.MENTION, DeliveryStatus.WORKING)))
        .isSameAs(refused);
    then(handler).shouldHaveNoInteractions();
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldIgnoreAMessageThatIsGoneBeforeItWasScreened() {
    // given
    given(channel.question(MESSAGE)).willReturn(Optional.empty());

    // when
    var run = pickUps.resume(UNSCREENED);

    // then
    assertThat(run).isEmpty();
    then(recorder).should().finish(UNSCREENED, DeliveryEnd.ignored());
    then(handler).shouldHaveNoInteractions();
  }

  @Test
  void shouldLeaveAMessageItCannotReadForTheNextStart() {
    // given
    var refused = SlackClientException.refused("conversations.replies", "missing_scope");
    given(channel.question(MESSAGE)).willThrow(refused);

    // when/then
    assertThatThrownBy(() -> pickUps.resume(UNSCREENED)).isSameAs(refused);
    then(recorder).shouldHaveNoInteractions();
  }
}
