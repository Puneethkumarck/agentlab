package com.agentlab.coach.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.Proposal;
import com.agentlab.coach.domain.turn.FinalReply;
import com.agentlab.coach.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.coach.infrastructure.engine.ProposalArguments;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ToolMapperTest {

  private final ToolMapper mapper = Mappers.getMapper(ToolMapper.class);

  @Test
  void shouldTakeEveryProposalAsTheModelWroteIt() {
    // given
    var arguments =
        new FinalAnswerArguments(
            "Noted.",
            List.of(),
            null,
            Arrays.asList(
                new ProposalArguments("Preference", "Likes code first", "code first", "m1"),
                null,
                new ProposalArguments("skill", null, null, null)));

    // when
    var reply = mapper.toDomain(arguments);

    // then
    assertThat(reply)
        .isEqualTo(
            new FinalReply(
                "Noted.",
                List.of(),
                null,
                List.of(
                    new Proposal(MemoryKind.PREFERENCE, "Likes code first", "code first", "m1"),
                    new Proposal(null, "", "", null))));
  }

  @Test
  void shouldProposeNothingWhenTheModelLeavesItOut() {
    // when
    var reply = mapper.toDomain(new FinalAnswerArguments("Hello.", List.of(), null, null));

    // then
    assertThat(reply).isEqualTo(new FinalReply("Hello.", List.of(), null, List.of()));
  }
}
