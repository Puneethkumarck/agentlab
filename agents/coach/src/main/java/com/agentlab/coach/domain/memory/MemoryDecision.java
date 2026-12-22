package com.agentlab.coach.domain.memory;

import java.util.ArrayList;
import java.util.List;

public record MemoryDecision(List<NewMemory> remembered, List<RefusedProposal> refused) {

  public static final MemoryDecision NOTHING = new MemoryDecision(List.of(), List.of());

  public MemoryDecision {
    remembered = List.copyOf(remembered);
    refused = List.copyOf(refused);
  }

  public MemoryDecision checked(List<MemoryVerdict> verdicts) {
    if (verdicts.size() != remembered.size()) {
      throw new IllegalArgumentException(
          "%d verdicts for %d memories".formatted(verdicts.size(), remembered.size()));
    }
    var supported = new ArrayList<NewMemory>();
    var allRefused = new ArrayList<>(refused);
    for (var index = 0; index < verdicts.size(); index++) {
      var memory = remembered.get(index);
      switch (verdicts.get(index)) {
        case SUPPORTED ->
            memory
                .clashWith(supported)
                .ifPresentOrElse(
                    reason -> allRefused.add(memory.refused(reason)), () -> supported.add(memory));
        case NOT_SUPPORTED -> allRefused.add(memory.refused(RefusalReason.NOT_SUPPORTED));
        case ABOUT_KNOWLEDGE -> allRefused.add(memory.refused(RefusalReason.KNOWN_FROM_REVIEWS));
        case ABOUT_THE_SUBJECT -> allRefused.add(memory.refused(RefusalReason.ABOUT_THE_SUBJECT));
      }
    }
    return new MemoryDecision(supported, allRefused);
  }

  public MemoryDecision unchecked() {
    var allRefused = new ArrayList<>(refused);
    remembered.forEach(memory -> allRefused.add(memory.refused(RefusalReason.NOT_CHECKED)));
    return new MemoryDecision(List.of(), allRefused);
  }
}
