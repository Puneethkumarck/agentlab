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

  private static final List<Numeral> ROMAN =
      List.of(
          new Numeral(100, "c"),
          new Numeral(90, "xc"),
          new Numeral(50, "l"),
          new Numeral(40, "xl"),
          new Numeral(10, "x"),
          new Numeral(9, "ix"),
          new Numeral(5, "v"),
          new Numeral(4, "iv"),
          new Numeral(1, "i"));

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
    var roman = new StringBuilder();
    var left = number;
    for (var numeral : ROMAN) {
      while (left >= numeral.value()) {
        roman.append(numeral.letters());
        left -= numeral.value();
      }
    }
    return roman.toString();
  }

  private record Numeral(int value, String letters) {}
}
