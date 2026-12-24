package com.agentlab.regulation.domain.search;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;

@RequiredArgsConstructor
class TextPieces {

  private static final Pattern WORDS = Pattern.compile(" ");

  private final String title;
  private final Predicate<String> fits;
  private final List<String> pieces = new ArrayList<>();
  private String piece = "";

  static Optional<List<String>> of(String title, String text, Predicate<String> fits) {
    var pieces = new TextPieces(title, fits);
    text.lines().forEach(pieces::addLine);
    pieces.close();
    return pieces.pieces.stream().allMatch(fits) ? Optional.of(pieces.pieces) : Optional.empty();
  }

  private void addLine(String line) {
    if (fits.test(titled(line))) {
      add("\n", line);
    } else {
      close();
      WORDS.splitAsStream(line).forEach(word -> add(" ", word));
    }
  }

  private void add(String separator, String next) {
    var longer = piece.isEmpty() ? next : piece + separator + next;
    if (!piece.isEmpty() && !fits.test(titled(longer))) {
      close();
      longer = next;
    }
    piece = longer;
  }

  private void close() {
    if (!piece.isEmpty()) {
      pieces.add(titled(piece));
      piece = "";
    }
  }

  private String titled(String text) {
    return title + "\n" + text;
  }
}
