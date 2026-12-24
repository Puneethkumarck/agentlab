package com.agentlab.regulation.application.controller.mapper;

import com.agentlab.regulation.api.model.AnswerResponse;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.CitationResponse;
import com.agentlab.regulation.api.model.CitedActResponse;
import com.agentlab.regulation.api.model.ClaimResponse;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.application.controller.ErrorCodes;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface QuestionMapper {

  String NOTICE =
      "This is not legal advice. It says what the cited provisions hold in the version named, not"
          + " whether anyone complies with them.";

  @Mapping(target = "text", source = "question")
  @Mapping(target = "acts", source = "acts", defaultExpression = "java(java.util.List.of())")
  Question toDomain(AskQuestionRequest request);

  default @Nullable SavedRunId toSavedRunId(@Nullable String savedRunId) {
    return savedRunId == null ? null : new SavedRunId(savedRunId);
  }

  default QuestionResponse toResponse(AnswerRun run) {
    var response =
        QuestionResponse.builder()
            .outcome(run.outcome())
            .errorCode(ErrorCodes.CODES.of(run.outcome()).orElse(null))
            .runId(run.runId().value());
    return switch (run) {
      case AnswerRun.Answered answered -> response.answer(toAnswer(answered)).build();
      case AnswerRun.NotFound notFound ->
          response.missingPart(notFound.missingPart()).outsideAct(notFound.outsideAct()).build();
      case AnswerRun.Stopped stopped -> response.build();
    };
  }

  default AnswerResponse toAnswer(AnswerRun.Answered answered) {
    return new AnswerResponse(
        answered.claims().stream()
            .map(claim -> toClaim(claim, answered.jurisdictionsOf(claim)))
            .toList(),
        answered.acts().stream().map(this::toAct).toList(),
        NOTICE);
  }

  ClaimResponse toClaim(CitedClaim claim, List<String> jurisdictions);

  CitationResponse toCitation(Citation citation);

  CitedActResponse toAct(ActDetails act);

  default String toText(ProvisionAddress address) {
    return address.toString();
  }
}
