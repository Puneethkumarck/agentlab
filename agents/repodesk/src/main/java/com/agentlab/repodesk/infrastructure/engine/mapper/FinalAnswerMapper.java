package com.agentlab.repodesk.infrastructure.engine.mapper;

import com.agentlab.repodesk.domain.answer.FinalAnswer;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface FinalAnswerMapper {

  @Mapping(target = "plain", source = "plain", defaultValue = "")
  @Mapping(target = "details", source = "details", defaultValue = "")
  @Mapping(target = "sources", source = "sources", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound")
  FinalAnswer toDomain(FinalAnswerArguments arguments);
}
