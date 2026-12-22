package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionPart;

import java.util.List;

public record ShownPart(
    HeldProvision provision, List<HeldProvision> above, int number, List<ProvisionPart> parts) {

  public ShownPart {
    above = List.copyOf(above);
    parts = List.copyOf(parts);
  }

  public String text() {
    return parts.get(number - 1).text();
  }

  public boolean isWhole() {
    return parts.size() == 1;
  }
}
