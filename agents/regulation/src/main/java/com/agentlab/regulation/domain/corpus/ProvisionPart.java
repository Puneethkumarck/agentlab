package com.agentlab.regulation.domain.corpus;

import java.util.List;
import java.util.Set;

public record ProvisionPart(String text, List<ProvisionAddress> holds, Set<PieceId> pieces) {

  public ProvisionPart {
    holds = List.copyOf(holds);
    pieces = Set.copyOf(pieces);
  }
}
