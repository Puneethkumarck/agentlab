package com.agentlab.repodesk.infrastructure.engine.mapper;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.FinalAnswer;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface FinalAnswerMapper {

  @Mapping(target = "kind", source = "kind", qualifiedByName = "answerKind")
  @Mapping(target = "plain", source = "plain", defaultValue = "")
  @Mapping(target = "details", source = "details", defaultValue = "")
  @Mapping(target = "sources", source = "sources", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  @Named("answerKind")
  default @Nullable AnswerKind answerKind(@Nullable String word) {
    return AnswerKind.named(word).orElse(null);
  }
}
