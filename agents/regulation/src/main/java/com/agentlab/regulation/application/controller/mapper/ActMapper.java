package com.agentlab.regulation.application.controller.mapper;

import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.domain.corpus.HeldAct;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ActMapper {

  default ActsResponse toResponse(List<HeldAct> acts) {
    var notices = acts.stream().map(act -> act.details().notice()).distinct().collect(joining(" "));
    return new ActsResponse(acts.stream().map(this::toResponse).toList(), notices);
  }

  @Mapping(target = ".", source = "details")
  ActResponse toResponse(HeldAct act);
}
