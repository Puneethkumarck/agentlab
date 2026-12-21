package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;

import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryHandlerTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final IncomingMessage ASKED =
      new IncomingMessage(MESSAGE, QUESTION, false, false, false, false);
  private static final Delivery MENTION =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
  private static final Delivery SCREENED =
      new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.RECEIVED);
  private static final AnswerRun RUN = new AnswerRun.NotFound(RunId.random(), "the limit");
  private static final IllegalStateException BROKEN = new IllegalStateException("broken");

  private final WorkGate gate = new WorkGate();

  @Mock private DeliveryRepository deliveries;
  @Mock private DeliveryRecorder recorder;
  @Mock private MentionHandler mentions;
  @Mock private MessageHandler messages;
  @Mock private QuestionReplier replier;
  @Mock private CapNotice cap;
  @Mock private Screener screener;

  private DeliveryHandler handler;

  static Stream<IncomingMessage> notForTheAgent() {
    return Stream.of(
        new IncomingMessage(MESSAGE, QUESTION, true, false, false, false),
        new IncomingMessage(MESSAGE, QUESTION, false, false, true, false),
        new IncomingMessage(MESSAGE, QUESTION, false, false, false, true));
  }

  @BeforeEach
  void setUp() {
    handler =
        new DeliveryHandler(deliveries, recorder, gate, mentions, messages, replier, cap, screener);
  }

  @Test
  void shouldTakeUpAMentionItHasNotSeen() {
    // given
    given(deliveries.save(MENTION)).willReturn(true);

    // when
    var received = handler.receive(DeliveryKind.MENTION, ASKED);

    // then
    assertThat(received).contains(MENTION);
  }

  @Test
  void shouldLeaveAMessageItHasSeen() {
    // given
    given(deliveries.save(SCREENED)).willReturn(false);

    // when
    var received = handler.receive(DeliveryKind.MESSAGE, ASKED);

    // then
    assertThat(received).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("notForTheAgent")
  void shouldSaveWhatCodeDropsAsIgnored(IncomingMessage incoming) {
    // given
    var ignored = new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.IGNORED);
    given(deliveries.save(ignored)).willReturn(true);

    // when
    var received = handler.receive(DeliveryKind.MENTION, incoming);

    // then
    assertThat(received).isEmpty();
  }

  @Test
  void shouldSaveAMessageAsIgnoredWhenNothingIsScreened() {
    // given
    var mentionsOnly =
        new DeliveryHandler(deliveries, recorder, gate, mentions, messages, replier, cap, null);
    var ignored = new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.IGNORED);
    given(deliveries.save(ignored)).willReturn(true);

    // when
    var received = mentionsOnly.receive(DeliveryKind.MESSAGE, ASKED);

    // then
    assertThat(received).isEmpty();
  }

  @Test
  void shouldHandleAMentionAsAMention() {
    // given
    given(mentions.handle(MENTION, QUESTION)).willReturn(Optional.of(RUN));

    // when
    var run = handler.handle(MENTION, QUESTION);

    // then
    assertThat(run).contains(RUN);
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldRecordAFailure() {
    // given
    given(messages.handle(SCREENED, QUESTION)).willThrow(BROKEN);

    // when/then
    assertThatThrownBy(() -> handler.handle(SCREENED, QUESTION)).isSameAs(BROKEN);
    then(recorder).should().finish(SCREENED, DeliveryEnd.failed());
  }

  @Test
  void shouldNotRecordAFailureOfTheStopItself() {
    // given
    given(replier.replyAsItStands(MENTION)).willThrow(BROKEN);
    gate.close();

    // when/then
    assertThatThrownBy(() -> handler.answerOffered(MENTION))
        .isInstanceOf(AgentStoppingException.class);
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotAnswerAMentionTheCapHoldsBack() {
    // given
    given(cap.holdsBack(MENTION)).willReturn(true);

    // when
    var run = handler.handle(MENTION, QUESTION);

    // then
    assertThat(run).isEmpty();
    then(mentions).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotAnswerAPickedUpQuestionTheCapHoldsBack() {
    // given
    given(cap.holdsBackSilently(SCREENED)).willReturn(true);

    // when
    var run = handler.answer(SCREENED, QUESTION);

    // then
    assertThat(run).isEmpty();
    then(replier).shouldHaveNoInteractions();
  }
}
