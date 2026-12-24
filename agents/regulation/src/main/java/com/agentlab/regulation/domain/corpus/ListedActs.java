package com.agentlab.regulation.domain.corpus;

import java.util.List;

public record ListedActs(List<HeldAct> held, List<ActDetails> local) {

  public ListedActs {
    held = List.copyOf(held);
    local = List.copyOf(local);
  }

  public boolean isLocal(HeldAct act) {
    return local.stream().anyMatch(other -> other.key().equals(act.details().key()));
  }

  public List<ActDetails> notPresent() {
    var keys = held.stream().map(act -> act.details().key()).toList();
    return local.stream().filter(act -> !keys.contains(act.key())).toList();
  }
}
