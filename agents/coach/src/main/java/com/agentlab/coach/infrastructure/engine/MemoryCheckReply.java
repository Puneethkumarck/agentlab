package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.memory.MemoryVerdict;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

record MemoryCheckReply(List<Checked> verdicts) {

  List<String> problems(int proposals) {
    var numbers = verdicts.stream().map(Checked::proposal).sorted().toList();
    return numbers.equals(IntStream.rangeClosed(1, proposals).boxed().toList())
        ? List.of()
        : List.of("give exactly one verdict for each proposal from 1 to " + proposals);
  }

  List<MemoryVerdict> inOrder() {
    return verdicts.stream()
        .sorted(Comparator.comparingInt(Checked::proposal))
        .map(Checked::verdict)
        .toList();
  }

  record Checked(int proposal, MemoryVerdict verdict) {}
}
