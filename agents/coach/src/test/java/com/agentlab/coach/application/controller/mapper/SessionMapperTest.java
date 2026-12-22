package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.newFact;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.ForkPointResponse;
import com.agentlab.coach.api.model.TurnResponse.RefusedMemoryResponse;
import com.agentlab.coach.api.model.TurnResponse.RememberedResponse;
import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.RefusalReason;
import com.agentlab.coach.domain.memory.RefusedProposal;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.ForkPoint;
import com.agentlab.coach.domain.turn.TurnRun;
import com.agentlab.platform.run.RunId;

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

  @Test
  void shouldListWhatWasRememberedAndWhatWasRefused() {
    // given
    var runId = new RunId(new UUID(1, 1));
    var remembered = newFact("Is a nurse", "I am a nurse.", null);
    var refused = new RefusedProposal(null, "Is a pilot", RefusalReason.UNKNOWN_KIND);
    var run =
        new TurnRun.Replied(
            runId,
            null,
            CoachReply.answered("Noted.", List.of()),
            new MemoryDecision(List.of(remembered), List.of(refused)));

    // when
    var response = mapper.toResponse(run);

    // then
    assertThat(response)
        .isEqualTo(
            answered(runId.value(), "Noted.").toBuilder()
                .remembered(List.of(new RememberedResponse(remembered.id(), "FACT", "Is a nurse")))
                .refused(List.of(new RefusedMemoryResponse(null, "Is a pilot", "UNKNOWN_KIND")))
                .build());
  }
}
