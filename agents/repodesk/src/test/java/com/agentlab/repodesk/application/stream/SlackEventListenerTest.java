package com.agentlab.repodesk.application.stream;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;

import com.agentlab.repodesk.application.stream.mapper.MessageEventMapper;
import com.agentlab.repodesk.application.stream.mapper.ReactionEventMapper;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryHandler;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.DeliveryStatus;
import com.agentlab.repodesk.domain.channel.IncomingMessage;
import com.agentlab.repodesk.domain.channel.JoinHandler;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.OfferHandler;
import com.agentlab.repodesk.domain.channel.PickUpHandler;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.channel.WorkGate;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.feedback.FeedbackHandler;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SlackEventListenerTest {

  private static final JsonElement MENTION =
      JsonParser.parseString(
          "{\"event\":{\"type\":\"app_mention\",\"channel\":\"C1\",\"ts\":\"1.2\"}}");
  private static final MessageEvent EVENT =
      new MessageEvent("C1", null, null, null, "1.2", null, null, null, null);
  private static final JsonElement REACTION =
      JsonParser.parseString(
          """
          {"event":{"type":"reaction_added","user":"U1","reaction":"eyes",
           "item":{"type":"message","channel":"C1","ts":"1.2"}}}
          """);
  private static final ReactionEvent REACTED =
      new ReactionEvent("U1", "eyes", new ReactionEvent.Item("message", "C1", "1.2"));
  private static final JsonElement THUMB_ADDED =
      JsonParser.parseString(
          """
          {"event":{"type":"reaction_added","user":"U1","reaction":"-1",
           "item":{"type":"message","channel":"C1","ts":"1.5"}}}
          """);
  private static final JsonElement THUMB_REMOVED =
      JsonParser.parseString(
          """
          {"event":{"type":"reaction_removed","user":"U1","reaction":"-1",
           "item":{"type":"message","channel":"C1","ts":"1.5"}}}
          """);
  private static final ReactionEvent THUMBED =
      new ReactionEvent("U1", "-1", new ReactionEvent.Item("message", "C1", "1.5"));
  private static final Reaction THUMB = new Reaction("C1", "1.5", "U1", "-1");
  private static final Reaction EYES = new Reaction("C1", "1.2", "U1", "eyes");
  private static final Question QUESTION = Question.of("Where is the limit?", "U1");
  private static final MessageRef MESSAGE = new MessageRef("C1", "1.2", null);
  private static final IncomingMessage ASKED =
      new IncomingMessage(MESSAGE, QUESTION, false, false, false, false);
  private static final Delivery RECEIVED =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.RECEIVED);

  private final WorkGate gate = new WorkGate();

  @Mock private DeliveryHandler deliveries;
  @Mock private OfferHandler offers;
  @Mock private PickUpHandler pickUps;
  @Mock private JoinHandler joins;
  @Mock private FeedbackHandler feedback;
  @Mock private MessageEventMapper mapper;
  @Mock private ReactionEventMapper reactions;
  @Mock private ExecutorService slackWork;
  @Mock private Runnable acknowledge;
  @Captor private ArgumentCaptor<Runnable> work;

  private SlackEventListener listener;

  @BeforeEach
  void setUp() {
    listener =
        new SlackEventListener(
            deliveries, offers, pickUps, joins, feedback, gate, mapper, reactions, slackWork);
  }

  @Test
  void shouldSaveThenAcknowledgeThenWork() {
    // given
    given(mapper.toDomain(EVENT)).willReturn(ASKED);
    given(deliveries.receive(DeliveryKind.MENTION, ASKED)).willReturn(Optional.of(RECEIVED));

    // when
    listener.accept(MENTION, acknowledge);

    // then
    var order = inOrder(deliveries, acknowledge, slackWork);
    then(deliveries).should(order).receive(DeliveryKind.MENTION, ASKED);
    then(acknowledge).should(order).run();
    then(slackWork).should(order).execute(work.capture());
  }

  @Test
  void shouldNotAcknowledgeWhatItCouldNotSave() {
    // given
    given(mapper.toDomain(EVENT)).willReturn(ASKED);
    willThrow(DatabaseUnavailableException.of(new IllegalStateException("away")))
        .given(deliveries)
        .receive(DeliveryKind.MENTION, ASKED);

    // when
    listener.accept(MENTION, acknowledge);

    // then
    then(acknowledge).shouldHaveNoInteractions();
    then(slackWork).shouldHaveNoInteractions();
  }

  @Test
  void shouldWorkOnASavedMessageWhoseAcknowledgementFailed() {
    // given
    given(mapper.toDomain(EVENT)).willReturn(ASKED);
    given(deliveries.receive(DeliveryKind.MENTION, ASKED)).willReturn(Optional.of(RECEIVED));
    willThrow(new IllegalStateException("closed")).given(acknowledge).run();
    listener.accept(MENTION, acknowledge);
    then(slackWork).should().execute(work.capture());

    // when
    work.getValue().run();

    // then
    then(deliveries).should().handle(RECEIVED, QUESTION);
  }

  @Test
  void shouldAcknowledgeAnEventItCannotRead() {
    // when
    listener.accept(JsonParser.parseString("{\"event\":{}}"), acknowledge);

    // then
    then(acknowledge).should().run();
  }

  @Test
  void shouldTakeNoEventOnceTheAgentIsStopping() {
    // given
    gate.close();

    // when
    listener.accept(MENTION, acknowledge);

    // then
    then(deliveries).shouldHaveNoInteractions();
    then(acknowledge).shouldHaveNoInteractions();
  }

  @Test
  void shouldLookForRepliesBeforeItResumesAnything() {
    // given
    var answered = new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.WORKING);
    given(pickUps.isAlreadyAnswered(answered)).willReturn(true);
    given(pickUps.isAlreadyAnswered(RECEIVED)).willReturn(false);
    listener.pickUp(List.of(answered, RECEIVED));
    then(slackWork).should().execute(work.capture());
    work.getValue().run();
    then(slackWork).should(times(2)).execute(work.capture());

    // when
    work.getValue().run();

    // then
    then(pickUps).should().resume(RECEIVED);
    then(pickUps).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldNotAcknowledgeAnAcceptanceItCouldNotSave() {
    // given
    given(reactions.toDomain(REACTED)).willReturn(Optional.of(EYES));
    given(offers.accept(EYES))
        .willThrow(DatabaseUnavailableException.of(new IllegalStateException("away")));

    // when
    listener.accept(REACTION, acknowledge);

    // then
    then(acknowledge).shouldHaveNoInteractions();
    then(slackWork).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotAcknowledgeAnAcceptanceWhileItDoesNotKnowItsOwnId() {
    // given
    given(reactions.toDomain(REACTED)).willReturn(Optional.of(EYES));
    given(offers.accept(EYES)).willThrow(SlackClientException.refused("auth.test", "invalid_auth"));

    // when
    listener.accept(REACTION, acknowledge);

    // then
    then(acknowledge).shouldHaveNoInteractions();
  }

  @Test
  void shouldGoOnWithTheOthersWhenOneCannotBeLookedAt() {
    // given
    var broken = new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.WORKING);
    given(pickUps.isAlreadyAnswered(broken)).willThrow(new IllegalStateException("broken"));
    given(pickUps.isAlreadyAnswered(RECEIVED)).willReturn(false);
    listener.pickUp(List.of(broken, RECEIVED));
    then(slackWork).should().execute(work.capture());
    work.getValue().run();
    then(slackWork).should(times(2)).execute(work.capture());

    // when
    work.getValue().run();

    // then
    then(pickUps).should().resume(RECEIVED);
  }

  @Test
  void shouldSaveAThumbBeforeItAcknowledges() {
    // given
    given(reactions.toDomain(THUMBED)).willReturn(Optional.of(THUMB));

    // when
    listener.accept(THUMB_ADDED, acknowledge);

    // then
    var order = inOrder(feedback, acknowledge);
    then(feedback).should(order).add(THUMB);
    then(acknowledge).should(order).run();
  }

  @Test
  void shouldRemoveAThumbBeforeItAcknowledges() {
    // given
    given(reactions.toDomain(THUMBED)).willReturn(Optional.of(THUMB));

    // when
    listener.accept(THUMB_REMOVED, acknowledge);

    // then
    var order = inOrder(feedback, acknowledge);
    then(feedback).should(order).remove(THUMB);
    then(acknowledge).should(order).run();
  }

  @Test
  void shouldNotAcknowledgeAThumbItCouldNotSave() {
    // given
    given(reactions.toDomain(THUMBED)).willReturn(Optional.of(THUMB));
    willThrow(DatabaseUnavailableException.of(new IllegalStateException("away")))
        .given(feedback)
        .add(THUMB);

    // when
    listener.accept(THUMB_ADDED, acknowledge);

    // then
    then(acknowledge).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotAcknowledgeARemovalItCouldNotSave() {
    // given
    given(reactions.toDomain(THUMBED)).willReturn(Optional.of(THUMB));
    willThrow(DatabaseUnavailableException.of(new IllegalStateException("away")))
        .given(feedback)
        .remove(THUMB);

    // when
    listener.accept(THUMB_REMOVED, acknowledge);

    // then
    then(acknowledge).shouldHaveNoInteractions();
  }
}
