package com.agentlab.coach.domain.memory;

import java.util.List;

public record MemoryDecision(List<NewMemory> remembered, List<RefusedProposal> refused) {

  public static final MemoryDecision NOTHING = new MemoryDecision(List.of(), List.of());

  public MemoryDecision {
    remembered = List.copyOf(remembered);
    refused = List.copyOf(refused);
  }
}
