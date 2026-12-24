package com.agentlab.regulation.application.controller.mapper;

import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.api.model.NotPresentActResponse;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ListedActs;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ActMapper {

  default ActsResponse toResponse(ListedActs acts) {
    var notices =
        acts.held().stream().map(act -> act.details().notice()).distinct().collect(joining(" "));
    return new ActsResponse(
        acts.held().stream().map(act -> toResponse(act, acts.isLocal(act))).toList(),
        acts.notPresent().stream().map(this::toResponse).toList(),
        notices);
  }

  @Mapping(target = ".", source = "act.details")
  @Mapping(target = "provisions", source = "act.provisions")
  ActResponse toResponse(HeldAct act, boolean local);

  NotPresentActResponse toResponse(ActDetails act);
}
