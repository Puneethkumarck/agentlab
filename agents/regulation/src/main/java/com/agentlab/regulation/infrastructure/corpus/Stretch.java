package com.agentlab.regulation.infrastructure.corpus;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

record Stretch(List<Token> tokens) {

  private static final Pattern START =
      Pattern.compile(
          "\\b(?:Articles?|[Pp]aragraphs?|[Pp]oints?|Titles?|Chapters?|Annex(?:es)?) "
              + "(?=\\(?\\d|\\([a-z]+\\)|[IVX]+\\b)"
              + "|\\bSections? [A-Z]+\\b"
              + "|\\b[Tt]his (?:Title|Chapter)\\b"
              + "|\\b[Tt]h(?:at|ose) (?:Article|paragraph|point)s?\\b(?! \\(?\\d)"
              + "|\\b[Tt]h(?:at|ose) (?:Title|Chapter)s?\\b(?! (?:\\d|[IVX]+\\b))"
              + "|\\bAnnex to (?:the )?(?:Regulation|Directive|Decision)\\b");
  private static final Set<TokenType> NEVER_FIRST_AFTER_OTHER_WORDS =
      EnumSet.of(TokenType.ACT, TokenType.THIS_ACT, TokenType.THAT_ACT, TokenType.THIS_PROVISION);
  private static final Set<TokenType> NEVER_LAST =
      EnumSet.of(
          TokenType.AND,
          TokenType.COMMA,
          TokenType.TO,
          TokenType.OF,
          TokenType.RESPECTIVELY,
          TokenType.ARTICLE,
          TokenType.PARAGRAPH,
          TokenType.POINT,
          TokenType.TITLE,
          TokenType.CHAPTER);

  static List<Stretch> in(String line) {
    var stretches = new ArrayList<Stretch>();
    var start = START.matcher(line);
    var from = 0;
    while (start.find(from)) {
      var stretch = new Stretch(tokensFrom(line, start.start()));
      stretches.add(stretch);
      from = stretch.end();
    }
    return List.copyOf(stretches);
  }

  int start() {
    return tokens.getFirst().start();
  }

  int end() {
    return tokens.getLast().end();
  }

  String codes() {
    return tokens.stream()
        .map(token -> String.valueOf(token.type().getCode()))
        .collect(Collectors.joining());
  }

  private static List<Token> tokensFrom(String line, int start) {
    var tokens = new ArrayList<Token>();
    var next = tokenAt(line, start);
    while (next.isPresent() && continues(tokens, next.get())) {
      tokens.add(next.get());
      next = tokenAt(line, next.get().end());
    }
    while (tokens.size() > 1 && NEVER_LAST.contains(tokens.getLast().type())) {
      tokens.removeLast();
    }
    return List.copyOf(tokens);
  }

  private static boolean continues(List<Token> before, Token next) {
    if (next.is(TokenType.UNKNOWN_SOURCE) || next.is(TokenType.THEREOF)) {
      return !before.getLast().is(TokenType.ACT);
    }
    return !NEVER_FIRST_AFTER_OTHER_WORDS.contains(next.type())
        || before.getLast().is(TokenType.OF)
        || before.getLast().is(TokenType.TO);
  }

  private static Optional<Token> tokenAt(String line, int position) {
    var start = position < line.length() && line.charAt(position) == ' ' ? position + 1 : position;
    return Stream.of(TokenType.values())
        .flatMap(type -> read(type, line, start).stream())
        .findFirst();
  }

  private static Optional<Token> read(TokenType type, String line, int start) {
    var form =
        type.getPattern().matcher(line).region(start, line.length()).useTransparentBounds(true);
    return form.lookingAt()
        ? Optional.of(new Token(type, start, form.end(), form.group()))
        : Optional.empty();
  }
}
