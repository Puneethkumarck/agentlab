package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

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

  @Mock private SlackChannel channel;
  @Mock private Offers offers;
  @Mock private QuestionReplier replier;
  @InjectMocks private OfferHandler handler;

  @Test
  void shouldOpenTheOfferBeforeItIsShown() {
    // when
    handler.offer(MESSAGE);

    // then
    var order = inOrder(offers, channel);
    then(offers).should(order).open(MESSAGE);
    then(channel).should(order).showOffer(MESSAGE);
    then(offers).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldWithdrawAnOfferThatCannotBeShown() {
    // given
    var refused = SlackClientException.refused("reactions.add", "is_archived");
    willThrow(refused).given(channel).showOffer(MESSAGE);

    // when/then
    assertThatThrownBy(() -> handler.offer(MESSAGE)).isSameAs(refused);
    then(offers).should().take("C1", TIMESTAMP);
  }

  @Test
  void shouldKeepAnOfferThatMayBeShown() {
    // given
    var unavailable = SlackServerException.of("reactions.add", "HTTP 500", null);
    willThrow(unavailable).given(channel).showOffer(MESSAGE);

    // when/then
    assertThatThrownBy(() -> handler.offer(MESSAGE)).isSameAs(unavailable);
    then(offers).should().open(MESSAGE);
    then(offers).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldReplyWhenAPersonAcceptsAnOffer() {
    // given
    var run = new AnswerRun.NotFound(RunId.random(), "the limit");
    given(channel.agentId()).willReturn(AGENT);
    given(offers.take("C1", TIMESTAMP)).willReturn(Optional.of(MESSAGE));
    given(replier.replyToOffered(MESSAGE)).willReturn(Optional.of(run));

    // when
    var replied = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "eyes"));

    // then
    assertThat(replied).contains(run);
  }

  @Test
  void shouldDoNothingWithoutAnOpenOffer() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(offers.take("C1", TIMESTAMP)).willReturn(Optional.empty());

    // when
    var replied = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "eyes"));

    // then
    assertThat(replied).isEmpty();
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldKeepTheOfferOpenAfterItsOwnReaction() {
    // given
    given(channel.agentId()).willReturn(AGENT);

    // when
    var replied = handler.accept(new Reaction("C1", TIMESTAMP, AGENT, "eyes"));

    // then
    assertThat(replied).isEmpty();
    then(offers).shouldHaveNoInteractions();
  }

  @Test
  void shouldIgnoreOtherEmojis() {
    // when
    var replied = handler.accept(new Reaction("C1", TIMESTAMP, "U1", "thumbsup"));

    // then
    assertThat(replied).isEmpty();
    then(offers).shouldHaveNoInteractions();
    then(channel).shouldHaveNoInteractions();
  }
}
