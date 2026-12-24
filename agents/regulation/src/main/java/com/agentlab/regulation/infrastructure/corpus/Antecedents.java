package com.agentlab.regulation.infrastructure.corpus;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
class Antecedents {

  private final Optional<Antecedents> outside;
  private final List<List<Named>> references = new ArrayList<>();

  void add(List<Named> reference) {
    references.add(List.copyOf(reference));
  }

  List<Named> last(JapanesePlaceLevel level, boolean isMany) {
    for (var reference : references.reversed()) {
      var places =
          reference.stream()
              .filter(named -> named.names(level))
              .map(named -> new Named(named.place().upTo(level), named.from()))
              .distinct()
              .toList();
      if (!places.isEmpty()) {
        return isMany || places.size() == 1 ? places : List.of();
      }
    }
    return outside.map(before -> before.last(level, isMany)).orElse(List.of());
  }

  record Named(JapanesePlace place, JapanesePlaceLevel from) {

    private boolean names(JapanesePlaceLevel level) {
      return from.compareTo(level) <= 0 && place.names(level);
    }
  }
}
