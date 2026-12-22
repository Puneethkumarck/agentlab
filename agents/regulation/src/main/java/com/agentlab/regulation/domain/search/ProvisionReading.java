package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import java.util.List;

public record ProvisionReading(ProvisionText text, List<HeldProvision> above) {

  public ProvisionReading {
    above = List.copyOf(above);
  }
}
