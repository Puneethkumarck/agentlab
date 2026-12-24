package com.agentlab.regulation.application.controller.mapper;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.api.model.NotPresentActResponse;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ListedActs;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ActMapperTest {

  private final ActMapper mapper = Mappers.getMapper(ActMapper.class);

  @Test
  void shouldGiveEachActWithItsDetailsAndItsNotice() {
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
                    2,
                    "Land of lamps",
                    "The lamps act is made up.",
                    List.of("Second act on lamps"),
                    false),
                new ActResponse(
                    "chimes",
                    "The chimes act",
                    "Act on chimes",
                    "TEST-chimes",
                    LocalDate.parse("2026-01-31"),
                    URI.create("https://example.org/chimes"),
                    "Made up for tests",
                    3,
                    "Land of chimes",
                    "The chimes act is made up.",
                    List.of("Second act on chimes"),
                    true)),
            List.of(
                new NotPresentActResponse(
                    "gongs",
                    "The gongs act",
                    "Act on gongs",
                    "TEST-gongs",
                    LocalDate.parse("2026-01-31"),
                    URI.create("https://example.org/gongs"),
                    "Made up for tests",
                    "Land of gongs")),
            "The lamps act is made up. The chimes act is made up.");

    // when
    var response =
        mapper.toResponse(
            new ListedActs(
                List.of(new HeldAct(details("lamps"), 2), new HeldAct(details("chimes"), 3)),
                List.of(details("chimes"), details("gongs"))));

    // then
    assertThat(response).isEqualTo(expected);
  }

  @Test
  void shouldGiveTheNoticeOfEachActHeldOnce() {
    // given
    var lamps = new HeldAct(details("lamps"), 2);
    var oil =
        new HeldAct(details("oil").toBuilder().notice("The lamps act is made up.").build(), 1);
    var bells = new HeldAct(details("bells"), 3);

    // when
    var response = mapper.toResponse(new ListedActs(List.of(lamps, oil, bells), List.of()));

    // then
    assertThat(response.notice()).isEqualTo("The lamps act is made up. The bells act is made up.");
  }
}
