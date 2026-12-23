package com.agentlab.regulation.application.corpus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;

import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;

@ExtendWith(MockitoExtension.class)
class CorpusReadinessTest {

  @Mock private ApplicationAvailability availability;
  @InjectMocks private CorpusReadiness readiness;

  @Test
  void shouldRefuseWhileTheAgentTakesNoTraffic() {
    // given
    given(availability.getReadinessState()).willReturn(ReadinessState.REFUSING_TRAFFIC);

    // when
    var thrown = catchThrowable(readiness::refuseUntilStored);

    // then
    assertThat(thrown).isInstanceOf(LawsNotLoadedException.class);
  }

  @Test
  void shouldRefuseNothingOnceTheAgentIsReady() {
    // given
    given(availability.getReadinessState()).willReturn(ReadinessState.ACCEPTING_TRAFFIC);

    // when / then
    assertThatCode(readiness::refuseUntilStored).doesNotThrowAnyException();
  }
}
