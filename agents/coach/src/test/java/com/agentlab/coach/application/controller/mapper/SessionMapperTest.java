package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.ForkPointResponse;
import com.agentlab.coach.domain.session.ForkPoint;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class SessionMapperTest {

  private final SessionMapper mapper = Mappers.getMapper(SessionMapper.class);

  @Test
  void shouldNameTheOriginOfAFork() {
    // given
    var origin = new UUID(0, 9);
    var fork = emptySession().toBuilder().forkedFrom(new ForkPoint(origin, 3)).build();

    // when
    var response = mapper.toResponse(fork);

    // then
    assertThat(response)
        .isEqualTo(
            SessionResponse.builder()
                .id(fork.id())
                .learner(ADA.name())
                .openedAt(MONDAY)
                .turns(List.of())
                .forkedFrom(new ForkPointResponse(origin, 3))
                .build());
  }
}
