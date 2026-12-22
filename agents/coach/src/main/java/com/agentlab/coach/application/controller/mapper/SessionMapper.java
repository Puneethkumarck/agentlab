package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.SendTurnRequest;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.StoredTurnResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.api.model.TurnResponse.RefusedMemoryResponse;
import com.agentlab.coach.api.model.TurnResponse.RememberedResponse;
import com.agentlab.coach.application.controller.ErrorCodes;
import com.agentlab.coach.domain.memory.NewMemory;
import com.agentlab.coach.domain.memory.RefusedProposal;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.domain.turn.TurnRun;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface SessionMapper {

  @Mapping(target = "text", source = "message")
  LearnerMessage toDomain(SendTurnRequest request);

  @Mapping(target = "learner", source = "learner.name")
  SessionResponse toResponse(StudySession session);

  @Mapping(target = "runId", source = "runId.value")
  @Mapping(target = "message", source = "message.text")
  @Mapping(target = "material", source = "message.material")
  StoredTurnResponse toResponse(Turn turn);

  ReplyResponse toResponse(CoachReply reply);

  RememberedResponse toResponse(NewMemory memory);

  RefusedMemoryResponse toResponse(RefusedProposal refused);

  default TurnResponse toResponse(TurnRun run) {
    var response =
        TurnResponse.builder()
            .outcome(run.outcome())
            .errorCode(ErrorCodes.CODES.of(run.outcome()).orElse(null))
            .runId(run.runId().value())
            .remembered(List.of())
            .refused(List.of());
    return switch (run) {
      case TurnRun.Replied replied ->
          response
              .reply(toResponse(replied.reply()))
              .remembered(replied.memories().remembered().stream().map(this::toResponse).toList())
              .refused(replied.memories().refused().stream().map(this::toResponse).toList())
              .build();
      case TurnRun.Stopped stopped -> response.build();
    };
  }
}
