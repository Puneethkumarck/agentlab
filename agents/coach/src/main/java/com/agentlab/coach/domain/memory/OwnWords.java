package com.agentlab.coach.domain.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

final class OwnWords {

  private static final Pattern CODE_FENCE = Pattern.compile("^\\s*(```|~~~).*");
  private static final Pattern QUOTED_LINE = Pattern.compile("^\\s*>.*");
  private static final Pattern SENTENCE_END =
      Pattern.compile("(?:(?<=\\p{L}{4})\\.|[!?]+)[\"')\\]]*\\s(?=\\p{Lu})");

  private final List<String> pieces;

  private OwnWords(List<String> pieces) {
    this.pieces = pieces;
  }

  static OwnWords of(String message) {
    var pieces = new ArrayList<String>();
    var piece = new StringBuilder();
    var inCode = false;
    for (var line : message.lines().toList()) {
      var fence = CODE_FENCE.matcher(line).matches();
      if (fence || inCode || QUOTED_LINE.matcher(line).matches()) {
        pieces.add(level(piece.toString()));
        piece.setLength(0);
      } else {
        piece.append(line).append('\n');
      }
      inCode = fence != inCode;
    }
    pieces.add(level(piece.toString()));
    return new OwnWords(pieces);
  }

  static boolean contains(String text, String quote) {
    return !level(quote).isEmpty() && level(text).contains(level(quote));
  }

  Optional<String> sentencesAround(String quote) {
    var words = level(quote);
    return words.isEmpty()
        ? Optional.empty()
        : pieces.stream()
            .filter(piece -> piece.contains(words))
            .map(piece -> widened(piece, piece.indexOf(words), words.length()))
            .findFirst();
  }

  private static String widened(String piece, int start, int length) {
    var from = 0;
    var ends = SENTENCE_END.matcher(piece);
    while (ends.find()) {
      if (ends.end() <= start) {
        from = ends.end();
      } else if (ends.end() >= start + length) {
        return piece.substring(from, ends.end()).strip();
      }
    }
    return piece.substring(from).strip();
  }

  private static String level(String text) {
    return text.replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201c', '"')
        .replace('\u201d', '"')
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .replaceAll("[\\s\u00a0]+", " ")
        .strip();
  }
}
