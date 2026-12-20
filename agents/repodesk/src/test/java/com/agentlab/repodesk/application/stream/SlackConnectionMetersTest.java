package com.agentlab.repodesk.application.stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.agentlab.repodesk.application.config.SlackProperties;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SlackConnectionMetersTest {

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Mock private SlackSocket socket;
  @Mock private SlackProperties properties;
  @InjectMocks private SlackConnectionMeters binder;

  @ParameterizedTest
  @CsvSource({"true, 1", "false, 0"})
  void shouldShowWhetherSlackIsConnected(boolean connected, double expected) {
    // given
    given(properties.hasTokens()).willReturn(true);
    given(socket.isConnected()).willReturn(connected);
    binder.bindTo(meters);

    // when
    var shown = meters.get(SlackConnectionMeters.CONNECTED).gauge().value();

    // then
    assertThat(shown).isEqualTo(expected);
  }

  @Test
  void shouldShowNothingWithoutTokens() {
    // given
    given(properties.hasTokens()).willReturn(false);

    // when
    binder.bindTo(meters);

    // then
    assertThat(meters.getMeters()).isEmpty();
  }
}
