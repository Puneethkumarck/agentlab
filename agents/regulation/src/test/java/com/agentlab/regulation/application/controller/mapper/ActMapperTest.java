package com.agentlab.regulation.application.controller.mapper;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.domain.corpus.HeldAct;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ActMapperTest {

  private final ActMapper mapper = Mappers.getMapper(ActMapper.class);

  @Test
  void shouldGiveEachActWithItsDetailsAndTheNotice() {
    // given
    var expected =
        new ActsResponse(
            List.of(
                new ActResponse(
                    "lamps",
                    "The lamps act",
                    "Act on lamps",
                    "TEST-lamps",
                    LocalDate.parse("2026-01-31"),
                    URI.create("https://example.org/lamps"),
                    "Made up for tests",
                    2)),
            "Consolidated EU texts are documentation and have no legal effect. Only the acts"
                + " published in the Official Journal of the European Union are authentic. US public laws are shown as enacted, without later amendments.");

    // when
    var response = mapper.toResponse(List.of(new HeldAct(details("lamps"), 2)));

    // then
    assertThat(response).isEqualTo(expected);
  }
}
