package com.agentlab.regulation.application.controller.mapper;

import com.agentlab.regulation.api.model.ActResponse;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.domain.corpus.HeldAct;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ActMapper {

  String NOTICE =
      "Consolidated EU texts are documentation and have no legal effect. Only the acts published in"
          + " the Official Journal of the European Union are authentic. US public laws are shown as enacted,"
          + " without later amendments.";

  default ActsResponse toResponse(List<HeldAct> acts) {
    return new ActsResponse(acts.stream().map(this::toResponse).toList(), NOTICE);
  }

  @Mapping(target = ".", source = "details")
  ActResponse toResponse(HeldAct act);
}
