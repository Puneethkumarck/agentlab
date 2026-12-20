package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.repository.RepositoryName;
import com.agentlab.repodesk.domain.spending.DailyCap;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CapNoticeTest {

  private static final LocalDate DAY = LocalDate.of(2026, 3, 5);
  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Delivery MENTION =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.RECEIVED);
  private static final Delivery IN_PROGRESS =
      new Delivery(MESSAGE, DeliveryKind.MENTION, DeliveryStatus.WORKING);
  private static final Reply NOTICE = Reply.of(ReplyWriter.CAP_REACHED);

  private final WorkGate gate = new WorkGate();

  @Mock private DailyCap cap;
  @Mock private NoticeRepository notices;
  @Mock private SlackChannel channel;
  @Mock private DeliveryRecorder recorder;
  @Mock private QuestionReplier replier;

  private CapNotice notice;

  @BeforeEach
  void setUp() {
    var writer = new ReplyWriter(new RepositoryName("acme", "shop"), new OldPlans("plans/old"));
    notice = new CapNotice(cap, notices, channel, writer, recorder, replier, gate);
  }

  @Test
  void shouldHoldNothingBackBelowTheCap() {
    // given
    given(cap.reachedOn()).willReturn(Optional.empty());

    // when
    var heldBack = notice.holdsBack(MENTION);

    // then
    assertThat(heldBack).isFalse();
    then(notices).shouldHaveNoInteractions();
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldGiveTheFirstOneTheNotice() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(true);
    given(channel.reply(MESSAGE, NOTICE)).willReturn("1.5");

    // when
    var heldBack = notice.holdsBack(MENTION);

    // then
    assertThat(heldBack).isTrue();
    then(recorder).should().finish(MENTION, DeliveryEnd.replied("1.5"));
    then(replier).shouldHaveNoInteractions();
  }

  @Test
  void shouldGiveTheNextOneNothing() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(false);

    // when
    var heldBack = notice.holdsBack(MENTION);

    // then
    assertThat(heldBack).isTrue();
    then(recorder).should().finish(MENTION, DeliveryEnd.ignored());
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldTakeAwayTheMarkOfAQuestionInProgress() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(false);

    // when
    notice.holdsBack(IN_PROGRESS);

    // then
    then(replier).should().showDone(MESSAGE);
  }

  @Test
  void shouldGiveBackANoticeSlackRefuses() {
    // given
    var refused = SlackClientException.refused("chat.postMessage", "is_archived");
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(true);
    given(channel.reply(MESSAGE, NOTICE)).willThrow(refused);

    // when/then
    assertThatThrownBy(() -> notice.holdsBack(MENTION)).isSameAs(refused);
    then(notices).should().giveBack(DAY, MESSAGE);
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldPostNothingWhileTheAgentStops() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(true);
    gate.close();

    // when/then
    assertThatThrownBy(() -> notice.holdsBack(MENTION)).isInstanceOf(AgentStoppingException.class);
    then(channel).shouldHaveNoInteractions();
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldKeepTheFailureOfSlackWhenTheNoticeCannotBeGivenBack() {
    // given
    var refused = SlackClientException.refused("chat.postMessage", "is_archived");
    given(cap.reachedOn()).willReturn(Optional.of(DAY));
    given(notices.claim(DAY, MESSAGE)).willReturn(true);
    given(channel.reply(MESSAGE, NOTICE)).willThrow(refused);
    willThrow(DatabaseUnavailableException.of(new IllegalStateException("away")))
        .given(notices)
        .giveBack(DAY, MESSAGE);

    // when/then
    assertThatThrownBy(() -> notice.holdsBack(IN_PROGRESS)).isSameAs(refused);
    then(replier).should().showDone(MESSAGE);
  }

  @Test
  void shouldHoldBackWithoutUsingUpTheNotice() {
    // given
    given(cap.reachedOn()).willReturn(Optional.of(DAY));

    // when
    var heldBack = notice.holdsBackSilently(IN_PROGRESS);

    // then
    assertThat(heldBack).isTrue();
    then(recorder).should().finish(IN_PROGRESS, DeliveryEnd.ignored());
    then(replier).should().showDone(MESSAGE);
    then(notices).shouldHaveNoInteractions();
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldSilentlyHoldNothingBackBelowTheCap() {
    // given
    given(cap.reachedOn()).willReturn(Optional.empty());

    // when
    var heldBack = notice.holdsBackSilently(IN_PROGRESS);

    // then
    assertThat(heldBack).isFalse();
    then(recorder).shouldHaveNoInteractions();
  }
}
