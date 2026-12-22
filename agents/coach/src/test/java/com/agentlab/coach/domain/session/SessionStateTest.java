package com.agentlab.coach.domain.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.coach.domain.exceptions.SessionClosedException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class SessionStateTest {

  private static final UUID ID = new UUID(0, 1);

  @Test
  void shouldTakeATurnWhenItIsOpenAndFree() {
    // given
    var state = new SessionState(ID, null, null);

    // when / then
    assertThatCode(() -> state.requireTurnPossible(MONDAY)).doesNotThrowAnyException();
  }

  @Test
  void shouldTakeATurnFromTheMomentALeaseEnds() {
    // given
    var state = new SessionState(ID, null, MONDAY);

    // when / then
    assertThatCode(() -> state.requireTurnPossible(MONDAY)).doesNotThrowAnyException();
  }

  @Test
  void shouldRefuseATurnAndACloseWhileItIsHeld() {
    // given
    var state = new SessionState(ID, null, MONDAY.plusNanos(1));

    // when / then
    assertThatThrownBy(() -> state.requireTurnPossible(MONDAY))
        .isInstanceOf(TurnInProgressException.class);
    assertThatThrownBy(() -> state.requireNotHeld(MONDAY))
        .isInstanceOf(TurnInProgressException.class);
    assertThatThrownBy(() -> state.needsClosing(MONDAY))
        .isInstanceOf(TurnInProgressException.class);
  }

  @Test
  void shouldRefuseATurnWhenItIsClosed() {
    // given
    var state = new SessionState(ID, MONDAY, null);

    // when / then
    assertThatThrownBy(() -> state.requireTurnPossible(MONDAY))
        .isInstanceOf(SessionClosedException.class);
  }

  @Test
  void shouldCloseOnce() {
    // when
    var needsClosing = new SessionState(ID, MONDAY, null).needsClosing(MONDAY);

    // then
    assertThat(needsClosing).isFalse();
  }
}
