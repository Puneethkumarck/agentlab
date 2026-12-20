package com.agentlab.repodesk.infrastructure.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.repodesk.domain.feedback.FeedbackRepository;
import com.agentlab.repodesk.domain.feedback.Thumb;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FeedbackMetersTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Mock private FeedbackRepository feedback;
  @InjectMocks private FeedbackMeters binder;

  @Test
  void shouldShowHowManyThumbsThereAreNow() {
    // given
    given(feedback.count(Thumb.UP)).willReturn(3);
    given(feedback.count(Thumb.DOWN)).willReturn(2, 1);
    binder.bindTo(meters);
    var down = meters.get(FeedbackMeters.NAME).tag("thumb", "down").gauge();
    var before = down.value();

    // when
    var after = down.value();

    // then
    assertThat(before).isEqualTo(2);
    assertThat(after).isEqualTo(1);
    assertThat(meters.get(FeedbackMeters.NAME).tag("thumb", "up").gauge().value()).isEqualTo(3);
  }
}
