package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.ProgressResponse;
import com.agentlab.coach.api.model.ProgressResponse.ConceptProgressResponse;
import com.agentlab.coach.domain.mastery.ConceptProgress;
import com.agentlab.coach.domain.mastery.Progress;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ProgressMapper {

  @Mapping(target = "dueQuestions", expression = "java(progress.dueQuestions())")
  ProgressResponse toResponse(Progress progress);

  @Mapping(target = "id", source = "concept.id")
  @Mapping(target = "title", source = "concept.title")
  ConceptProgressResponse toResponse(ConceptProgress progress);
}
