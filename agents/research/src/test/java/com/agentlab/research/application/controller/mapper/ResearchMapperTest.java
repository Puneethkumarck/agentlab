package com.agentlab.research.application.controller.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.api.model.ResearchResponse;
import com.agentlab.research.domain.research.ResearchRun;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

class ResearchMapperTest {

  private static final UUID RUN_UUID = UUID.fromString("3f2b6c1e-8a4d-4e7f-9b1a-2c3d4e5f6a7b");

  private final ResearchMapper mapper = Mappers.getMapper(ResearchMapper.class);

  @ParameterizedTest
  @CsvSource({
    "STEP_LIMIT, AGL-RES-0006",
    "BUDGET_EXHAUSTED, AGL-RES-0007",
    "TIMEOUT, AGL-RES-0008",
    "STAGNATED, AGL-RES-0009",
    "GUARD_TRIPPED, AGL-RES-0010",
    "MODEL_REFUSED, AGL-RES-0011"
  })
  void shouldMapStoppedRunToItsCodeWithoutReport(RunOutcome outcome, String code) {
    // when
    var response = mapper.toResponse(new ResearchRun.Stopped(new RunId(RUN_UUID), outcome));

    // then
    assertThat(response).isEqualTo(new ResearchResponse(outcome, code, RUN_UUID, null, null));
  }

  @Test
  void shouldRejectOutcomeThatIsNoStop() {
    // when/then
    assertThatThrownBy(() -> mapper.errorCodeOf(RunOutcome.ANSWERED))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Not a stop outcome: ANSWERED");
  }
}
