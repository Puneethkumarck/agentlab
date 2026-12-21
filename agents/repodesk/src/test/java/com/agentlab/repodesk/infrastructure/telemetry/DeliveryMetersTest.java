package com.agentlab.repodesk.infrastructure.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.DeliveryRepository;
import com.agentlab.repodesk.domain.channel.DeliveryStatus;
import com.agentlab.repodesk.domain.channel.MessageRef;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeliveryMetersTest {

  private static final Delivery OPEN =
      new Delivery(new MessageRef("C1", "1.1", null), DeliveryKind.MENTION, DeliveryStatus.WORKING);

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Mock private DeliveryRepository deliveries;
  @InjectMocks private DeliveryMeters binder;

  @Test
  void shouldShowHowManyMessagesAreNotFinished() {
    // given
    given(deliveries.unfinished()).willReturn(List.of(OPEN, OPEN));
    binder.bindTo(meters);

    // when
    var unfinished = meters.get(DeliveryMeters.UNFINISHED).gauge().value();

    // then
    assertThat(unfinished).isEqualTo(2);
  }
}
