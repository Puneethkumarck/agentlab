package com.agentlab.regulation.domain.search;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.Map;

public record SearchableAct(Act act, Map<ProvisionAddress, SearchEntry> entries) {

  public SearchableAct {
    entries = Map.copyOf(entries);
  }
}
