package com.agentlab.regulation.infrastructure.corpus;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
class Antecedents {

  private final @Nullable Antecedents outside;
  private final List<Mentioned> references = new ArrayList<>();

  void add(List<Named> reference) {
    references.add(new Mentioned(reference, Set.of()));
  }

  void addUnread(Set<JapanesePlaceLevel> levels) {
    references.add(new Mentioned(List.of(), levels));
  }

  List<Named> last(JapanesePlaceLevel level, boolean isMany) {
    for (var reference : references.reversed()) {
      if (reference.unread().contains(level)) {
        return List.of();
      }
      var places =
          reference.places().stream()
              .filter(named -> named.names(level))
              .map(named -> new Named(named.place().upTo(level), named.from()))
              .distinct()
              .toList();
      if (!places.isEmpty()) {
        return isMany || places.size() == 1 ? places : List.of();
      }
    }
    return outside == null ? List.of() : outside.last(level, isMany);
  }

  private record Mentioned(List<Named> places, Set<JapanesePlaceLevel> unread) {

    private Mentioned {
      places = List.copyOf(places);
      unread = Set.copyOf(unread);
    }
  }

  record Named(JapanesePlace place, JapanesePlaceLevel from) {

    boolean names(JapanesePlaceLevel level) {
      return from.compareTo(level) <= 0 && place.names(level);
    }
  }
}
