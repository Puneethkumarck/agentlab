package com.agentlab.regulation.infrastructure.corpus;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Locale;

@RequiredArgsConstructor
enum JapanesePlaceLevel {
  ARTICLE("Article %s"),
  PARAGRAPH("paragraph (%s)"),
  ITEM("item (%s)"),
  SUB_ITEM("(%s)");

  private final String form;

  static JapanesePlaceLevel atDepth(int depth) {
    return values()[depth];
  }

  static JapanesePlaceLevel ofWord(String word) {
    var name = word.toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(level -> name.equals(level.name()) || name.equals(level.name() + "S"))
        .findFirst()
        .orElseThrow();
  }

  int depth() {
    return ordinal();
  }

  String written(String label) {
    return form.formatted(label);
  }
}
