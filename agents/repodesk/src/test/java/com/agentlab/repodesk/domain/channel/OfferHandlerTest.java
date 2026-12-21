package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;

import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.domain.spending.DailyCap;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OfferHandlerTest {

  private static final String AGENT = "U9";
  private static final String TIMESTAMP = "1766142000.000100";
  private static final MessageRef MESSAGE = new MessageRef("C1", TIMESTAMP, "1766141000.000001");

  private static final Delivery ASKED =
      new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.RECEIVED);

  @Mock private SlackChannel channel;
  @Mock private DeliveryRepository deliveries;
  @Mock private DeliveryRecorder recorder;
  @Mock private DailyCap cap;
  @InjectMocks private OfferHandler handler;

  @Test
  void shouldOpenTheOfferBeforeItIsShown() {
    // when
    handler.offer(ASKED);

    // then
    var order = inOrder(deliveries, channel);
    then(deliveries).should(order).offer(ASKED);
    then(channel).should(order).showOffer(MESSAGE);
    then(deliveries).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldWithdrawAnOfferThatCannotBeShown() {
    // given
    var refused = SlackClientException.refused("reactions.add", "is_archived");
    willThrow(refused).given(channel).showOffer(MESSAGE);

    // when/then
    assertThatThrownBy(() -> handler.offer(ASKED)).isSameAs(refused);
    then(recorder).should().finish(ASKED, DeliveryEnd.ignored());
  }

  @Test
  void shouldKeepAnOfferThatMayBeShown() {
    // given
    var unavailable = SlackServerException.of("reactions.add", "HTTP 500", null);
    willThrow(unavailable).given(channel).showOffer(MESSAGE);

    // when/then
    assertThatThrownBy(() -> handler.offer(ASKED)).isSameAs(unavailable);
    then(deliveries).should().offer(ASKED);
    then(deliveries).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldTakeTheOfferAPersonAccepts() {
    // given
    var taken = new Delivery(MESSAGE, DeliveryKind.MESSAGE, DeliveryStatus.WORKING);
    given(channel.agentId()).willReturn(AGENT);
    given(deliveries.takeOffer("C1", TIMESTAMP)).willReturn(Optional.of(taken));

    // when
    var accepted = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "eyes"));

    // then
    assertThat(accepted).contains(taken);
  }

  @Test
  void shouldDoNothingWithoutAnOpenOffer() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(deliveries.takeOffer("C1", TIMESTAMP)).willReturn(Optional.empty());

    // when
    var accepted = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "eyes"));

    // then
    assertThat(accepted).isEmpty();
  }

  @Test
  void shouldKeepTheOfferOpenAfterItsOwnReaction() {
    // given
    given(channel.agentId()).willReturn(AGENT);

    // when
    var accepted = handler.accept(new Reaction("C1", TIMESTAMP, AGENT, "eyes"));

    // then
    assertThat(accepted).isEmpty();
    then(deliveries).shouldHaveNoInteractions();
  }

  @Test
  void shouldIgnoreOtherEmojis() {
    // when
    var accepted = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "thumbsup"));

    // then
    assertThat(accepted).isEmpty();
    then(deliveries).shouldHaveNoInteractions();
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldKeepTheOfferOpenWhenTheCapIsReached() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(cap.reachedOn()).willReturn(Optional.of(LocalDate.EPOCH));

    // when
    var accepted = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "eyes"));

    // then
    assertThat(accepted).isEmpty();
    then(deliveries).shouldHaveNoInteractions();
  }
}
