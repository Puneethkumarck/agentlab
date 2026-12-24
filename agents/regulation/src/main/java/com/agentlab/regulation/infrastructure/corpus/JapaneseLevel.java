package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ProvisionKind;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;

@RequiredArgsConstructor
enum JapaneseLevel {
  PARAGRAPH("enf4", ProvisionKind.PARAGRAPH, String::valueOf),
  ITEM("enf6", ProvisionKind.POINT, JapaneseLevel::roman),
  SUB_ITEM("enf9", ProvisionKind.POINT, position -> String.valueOf((char) ('a' + position - 1)));

  private static final List<String> ROMAN_ONES =
      List.of("", "i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix");

  private final String style;
  final ProvisionKind kind;
  private final IntFunction<String> label;

  static Optional<JapaneseLevel> ofStyle(String style) {
    return Arrays.stream(values()).filter(level -> level.style.equals(style)).findFirst();
  }

  String labelAt(int position) {
    return label.apply(position);
  }

  int above() {
    return ordinal() + 1;
  }

  static String roman(int number) {
    return "x".repeat(number / 10) + ROMAN_ONES.get(number % 10);
  }
}
