package com.agentlab.coach.application.controller.mapper;

import com.agentlab.coach.api.model.MemoryResponse;
import com.agentlab.coach.domain.memory.Memory;

import java.util.List;

import org.mapstruct.Mapper;

@Mapper
public interface MemoryMapper {

  List<MemoryResponse> toResponse(List<Memory> memories);
}
