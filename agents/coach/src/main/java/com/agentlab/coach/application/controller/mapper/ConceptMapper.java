package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.ConceptResponse;
import com.agentlab.coach.api.model.ConceptsResponse;
import com.agentlab.coach.api.model.ConceptsResponse.ConceptSummary;
import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ConceptMapper {

  @Mapping(target = "course", source = "title")
  ConceptsResponse toResponse(Course course);

  @Mapping(target = "questions", expression = "java(concept.questions().size())")
  ConceptSummary toSummary(Concept concept);

  ConceptResponse toResponse(Concept concept);
}
