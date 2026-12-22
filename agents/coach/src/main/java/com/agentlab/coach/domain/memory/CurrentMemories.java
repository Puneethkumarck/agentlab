package com.agentlab.coach.domain.memory;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

public record CurrentMemories(List<Memory> all) {

  private static final int MOST_SHOWN = 30;

  public CurrentMemories {
    all = all.stream().filter(memory -> memory.endedAt() == null).toList();
  }

  public List<Labelled> shown() {
    var newest = all.subList(Math.max(0, all.size() - MOST_SHOWN), all.size());
    return IntStream.range(0, newest.size())
        .mapToObj(index -> new Labelled("m" + (index + 1), newest.get(index)))
        .toList();
  }

  Optional<Memory> labelled(@Nullable String label) {
    return shown().stream()
        .filter(shown -> shown.label().equals(label))
        .map(Labelled::memory)
        .findFirst();
  }

  public record Labelled(String label, Memory memory) {}
}
