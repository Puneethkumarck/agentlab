package com.agentlab.coach.infrastructure.engine.mapper;

import static com.agentlab.coach.test.fixtures.ReviewFixtures.progress;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.mastery.Progress;
import com.agentlab.coach.domain.memory.MemoryKind;
import com.agentlab.coach.domain.memory.Proposal;
import com.agentlab.coach.domain.turn.FinalReply;
import com.agentlab.coach.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.coach.infrastructure.engine.ProgressToolResult;
import com.agentlab.coach.infrastructure.engine.ProgressToolResult.ConceptResult;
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

  @Test
  void shouldShowMasteryInWholePercentRoundedDown() {
    // given
    var progress = new Progress(List.of(progress("a", 0.9499), progress("b", 0.2, "a")));

    // when
    var result = mapper.toResult(progress);

    // then
    assertThat(result)
        .isEqualTo(
            new ProgressToolResult(
                2,
                List.of(
                    new ConceptResult("a", "READY", 94, List.of(), 1),
                    new ConceptResult("b", "WAITING", 20, List.of("a"), 1))));
  }
}
