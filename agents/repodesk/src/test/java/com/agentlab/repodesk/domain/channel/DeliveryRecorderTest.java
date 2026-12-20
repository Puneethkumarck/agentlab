package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryRecorderTest {

  private static final Delivery MENTION =
      new Delivery(
          new MessageRef("C1", "1766142000.000100", null),
          DeliveryKind.MENTION,
          DeliveryStatus.RECEIVED);
  private static final DeliveryEnd REPLIED = DeliveryEnd.replied("1766142030.000300");

  @Mock private DeliveryRepository deliveries;
  @InjectMocks private DeliveryRecorder recorder;

  @Test
  void shouldGoOnWhenTheDatabaseIsAway() {
    // given
    var away = DatabaseUnavailableException.of(new IllegalStateException("away"));
    willThrow(away).given(deliveries).finish(MENTION, REPLIED);

    // when/then
    assertThatCode(() -> recorder.finish(MENTION, REPLIED)).doesNotThrowAnyException();
  }

  @Test
  void shouldRecordThatWorkStarted() {
    // when
    recorder.working(MENTION);

    // then
    then(deliveries).should().working(MENTION);
  }
}
