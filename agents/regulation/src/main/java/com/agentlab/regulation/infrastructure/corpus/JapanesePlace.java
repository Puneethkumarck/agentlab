package com.agentlab.regulation.infrastructure.corpus;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

record JapanesePlace(String law, List<String> labels) {

  static final String THIS_ACT = "";

  JapanesePlace {
    labels = List.copyOf(labels);
  }

  static JapanesePlace in(String law) {
    return new JapanesePlace(law, List.of());
  }

  boolean isInThisAct() {
    return law.equals(THIS_ACT);
  }

  boolean names(JapanesePlaceLevel level) {
    return !label(level).isEmpty();
  }

  String label(JapanesePlaceLevel level) {
    return level.depth() < labels.size() ? labels.get(level.depth()) : "";
  }

  JapanesePlaceLevel level() {
    return JapanesePlaceLevel.atDepth(labels.size() - 1);
  }

  JapanesePlace above(JapanesePlaceLevel level) {
    return new JapanesePlace(law, labels.subList(0, Math.min(level.depth(), labels.size())));
  }

  JapanesePlace upTo(JapanesePlaceLevel level) {
    return new JapanesePlace(law, labels.subList(0, Math.min(level.depth() + 1, labels.size())));
  }

  JapanesePlace with(JapanesePlaceLevel level, String label) {
    var above =
        IntStream.range(0, level.depth()).mapToObj(place -> JapanesePlaceLevel.atDepth(place));
    return new JapanesePlace(law, Stream.concat(above.map(this::label), Stream.of(label)).toList());
  }

  String words() {
    return IntStream.range(0, labels.size())
        .filter(place -> !labels.get(place).isEmpty())
        .mapToObj(place -> JapanesePlaceLevel.atDepth(place).written(labels.get(place)))
        .collect(Collectors.joining(", "));
  }
}
