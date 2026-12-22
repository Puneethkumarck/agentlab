package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.ReplyResponse;
import com.agentlab.coach.api.model.SendTurnRequest;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.api.model.SessionResponse.StoredTurnResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.application.controller.ErrorCodes;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.domain.turn.TurnRun;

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

  default TurnResponse toResponse(TurnRun run) {
    var response =
        TurnResponse.builder()
            .outcome(run.outcome())
            .errorCode(ErrorCodes.CODES.of(run.outcome()).orElse(null))
            .runId(run.runId().value());
    return switch (run) {
      case TurnRun.Replied replied -> response.reply(toResponse(replied.reply())).build();
      case TurnRun.Stopped stopped -> response.build();
    };
  }
}
