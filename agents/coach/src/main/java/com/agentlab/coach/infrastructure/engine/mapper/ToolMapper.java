package com.agentlab.coach.infrastructure.engine.mapper;

import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.turn.FinalReply;
import com.agentlab.coach.infrastructure.engine.ConceptToolResult;
import com.agentlab.coach.infrastructure.engine.FinalAnswerArguments;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface ToolMapper {

  @Mapping(target = "text", source = "reply")
  @Mapping(target = "missingPart", source = "notFound")
  @Mapping(target = "concepts", source = "concepts", qualifiedByName = "distinct")
  FinalReply toDomain(FinalAnswerArguments arguments);

  ConceptToolResult toResult(Concept concept);

  @Named("distinct")
  default List<String> distinct(@Nullable List<@Nullable String> concepts) {
    return Objects.requireNonNullElse(concepts, List.<@Nullable String>of()).stream()
        .map(concept -> Objects.requireNonNullElse(concept, "").strip())
        .distinct()
        .toList();
  }
}
