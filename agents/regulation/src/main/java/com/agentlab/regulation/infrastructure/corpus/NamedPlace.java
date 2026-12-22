package com.agentlab.regulation.infrastructure.corpus;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

record NamedPlace(
    List<Token> tokens, Map<TokenType, List<Token>> levels, @Nullable Token governingAct) {

  private static final Set<TokenType> LEVELS =
      Set.of(
          TokenType.ARTICLE,
          TokenType.PARAGRAPH,
          TokenType.POINT,
          TokenType.TITLE,
          TokenType.CHAPTER,
          TokenType.SECTION,
          TokenType.ANNEX,
          TokenType.THIS_DIVISION);
  private static final Set<TokenType> ITEMS =
      Set.of(
          TokenType.NUMBER,
          TokenType.LABELS,
          TokenType.ROMAN,
          TokenType.AND,
          TokenType.COMMA,
          TokenType.TO);
  private static final Set<TokenType> ACTS =
      Set.of(TokenType.ACT, TokenType.THIS_ACT, TokenType.THAT_ACT, TokenType.THEREOF);

  private static final String LIST = "[nli](?:[&,>][nli])*";
  private static final String SUBPARAGRAPH = "(?:,s)*";
  private static final String SUBPARAGRAPH_BUT_NOT_OF_THE_NEXT = "(?:,s(?!fA))*";
  private static final String POINTS = "O" + LIST + SUBPARAGRAPH;
  private static final String PARAGRAPHS = "P" + LIST + SUBPARAGRAPH + "(?:," + POINTS + ")?";
  private static final String ARTICLES =
      "A" + LIST + SUBPARAGRAPH_BUT_NOT_OF_THE_NEXT + "(?:," + PARAGRAPHS + "|," + POINTS + ")?";
  private static final String NAMED_BY_SUBPARAGRAPH = "sf(?:" + ARTICLES + "|" + PARAGRAPHS + ")";
  private static final String TITLES = "T" + LIST + "(?:,C" + LIST + ")?";
  private static final String OTHERS = "C" + LIST + "|S(?:," + POINTS + ")?|X(?:" + LIST + ")?|h|v";
  private static final String CONTAINER =
      "(?:s|w|h|v|R|r|q|A"
          + LIST
          + SUBPARAGRAPH
          + "|P"
          + LIST
          + SUBPARAGRAPH
          + "|T"
          + LIST
          + "|X(?:"
          + LIST
          + ")?)";
  private static final Pattern PLACE =
      Pattern.compile(
          "(?:"
              + String.join(
                  "|", ARTICLES, PARAGRAPHS, POINTS, NAMED_BY_SUBPARAGRAPH, TITLES, OTHERS)
              + ")"
              + "(?:,?(?:y,?)?[f>]"
              + CONTAINER
              + ")*"
              + SUBPARAGRAPH_BUT_NOT_OF_THE_NEXT
              + "z?");

  static Optional<List<NamedPlace>> allIn(Stretch stretch) {
    var codes = stretch.codes();
    var place = PLACE.matcher(codes);
    var places = new ArrayList<NamedPlace>();
    var from = 0;
    while (place.region(from, codes.length()).lookingAt()) {
      var named = of(stretch.tokens().subList(from, place.end()));
      if (named.isEmpty()) {
        return Optional.empty();
      }
      places.add(named.get());
      if (place.end() == codes.length()) {
        return leavesALowerLevelOpen(places)
            ? Optional.empty()
            : Optional.of(underTheirAct(places));
      }
      if (codes.charAt(place.end()) != '&' && codes.charAt(place.end()) != ',') {
        return Optional.empty();
      }
      from = place.end() + 1;
    }
    return Optional.empty();
  }

  Optional<Token> act() {
    return Optional.ofNullable(governingAct);
  }

  Optional<Token> that() {
    return tokens.stream().filter(token -> token.is(TokenType.THAT_PROVISION)).findFirst();
  }

  boolean names(TokenType level) {
    return levels.containsKey(level);
  }

  int start() {
    return tokens.getFirst().start();
  }

  int end() {
    return tokens.getLast().end();
  }

  int endBeforeAct() {
    var ending =
        tokens.stream()
            .filter(token -> token.equals(governingAct))
            .findFirst()
            .map(tokens::indexOf)
            .orElse(tokens.size());
    while (ending < tokens.size() && ending > 1 && connects(tokens.get(ending - 1))) {
      ending--;
    }
    return tokens.get(ending - 1).end();
  }

  private static boolean connects(Token token) {
    return Set.of(TokenType.OF, TokenType.TO, TokenType.COMMA, TokenType.RESPECTIVELY)
        .contains(token.type());
  }

  private static Optional<NamedPlace> of(List<Token> tokens) {
    var levels = new EnumMap<TokenType, List<Token>>(TokenType.class);
    for (var index = 0; index < tokens.size(); index++) {
      var token = tokens.get(index);
      if (LEVELS.contains(token.type())
          && levels.put(token.type(), itemsAfter(token, tokens, index)) != null) {
        return Optional.empty();
      }
    }
    return Optional.of(
        new NamedPlace(
            List.copyOf(tokens),
            levels,
            tokens.stream().filter(token -> ACTS.contains(token.type())).findFirst().orElse(null)));
  }

  private static List<Token> itemsAfter(Token level, List<Token> tokens, int index) {
    if (level.is(TokenType.SECTION) || level.is(TokenType.THIS_DIVISION)) {
      return List.of(level);
    }
    var items =
        new ArrayList<>(
            tokens.subList(index + 1, tokens.size()).stream()
                .takeWhile(token -> ITEMS.contains(token.type()))
                .toList());
    while (!items.isEmpty() && connectsItems(items.getLast())) {
      items.removeLast();
    }
    return List.copyOf(items);
  }

  private static boolean connectsItems(Token token) {
    return token.is(TokenType.AND) || token.is(TokenType.COMMA) || token.is(TokenType.TO);
  }

  private static boolean leavesALowerLevelOpen(List<NamedPlace> places) {
    var deepest = Integer.MAX_VALUE;
    for (var place : places) {
      var level = place.highestLevel();
      if (!place.saysWhereItIs() && level > deepest) {
        return true;
      }
      deepest = Math.min(deepest, level);
    }
    return false;
  }

  private int highestLevel() {
    if (names(TokenType.ARTICLE)) {
      return 0;
    }
    if (names(TokenType.PARAGRAPH)) {
      return 1;
    }
    return names(TokenType.POINT) ? 2 : 0;
  }

  private boolean saysWhereItIs() {
    return tokens.stream()
        .anyMatch(
            token -> token.is(TokenType.THIS_PROVISION) || token.is(TokenType.THAT_PROVISION));
  }

  private static List<NamedPlace> underTheirAct(List<NamedPlace> places) {
    var named = new ArrayList<NamedPlace>();
    Token after = null;
    for (var place : places.reversed()) {
      var isGoverned = place.act().isEmpty() && place.that().isEmpty() && place.standsInAnAct();
      var governing = isGoverned ? after : place.governingAct();
      named.addFirst(new NamedPlace(place.tokens(), place.levels(), governing));
      after = place.standsInAnAct() ? governing : null;
    }
    return List.copyOf(named);
  }

  private boolean standsInAnAct() {
    return names(TokenType.ARTICLE) || names(TokenType.TITLE) || names(TokenType.ANNEX);
  }
}
