package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@RequiredArgsConstructor
class PlaceResolver {

  private static final Pattern ACT = Pattern.compile("\\b" + ActNumber.WRITTEN);
  private static final Pattern ANY_LAW_NAMED =
      Pattern.compile(
          ACT.pattern()
              + "|\\b(?:Regulation|Directive|Decision|Recommendation|Protocol|Agreement|Convention"
              + "|Charter|Statute|Act|Law|Rule)s?\\b|\\bTreat(?:y|ies)\\b|\\bTF?EU\\b");
  private static final Pattern ONE_NUMBERED_ACT =
      Pattern.compile("(?!.*(?:Regulation|Directive|Decision)s\\b)" + ActNumber.WRITTEN);
  private static final Pattern SENTENCE_END = Pattern.compile("\\. (?=\\p{Lu})");
  private static final Pattern QUOTE_OPEN = Pattern.compile("‘(?:[^’]|’(?=\\p{L}))*$");
  private static final Pattern ONE_OUTSIDE_ARTICLE =
      Pattern.compile(
          "(?<article>.*\\bArticle \\d+[a-z]?)(?<paragraph>\\([0-9a-z]+\\))?(?<rest>.*)");
  private static final Pattern MORE_THAN_ONE = Pattern.compile("\\b(?:and|or|to)\\b|, \\d");
  private static final Pattern LABEL = Pattern.compile("\\(([0-9a-z]+)\\)");

  private final HeldPlaces held;
  private final List<Named> namedBefore = new ArrayList<>();
  private final List<String> actsBefore = new ArrayList<>();

  private record Named(Set<TokenType> levels, List<ReferenceTarget> targets) {}

  private record Source(ProvisionAddress address, String line, boolean amends) {

    boolean isOfAnotherLaw(NamedPlace place) {
      return amends || QUOTE_OPEN.matcher(line.substring(0, place.start())).find();
    }
  }

  List<Reference> read(ProvisionAddress from, int lineStart, String line, boolean amends) {
    var references = new ArrayList<Reference>();
    var source = new Source(from, line, amends);
    var actsRead = 0;
    for (var stretch : Stretch.in(line)) {
      rememberActs(line.substring(actsRead, stretch.start()));
      actsRead = stretch.start();
      var places = NamedPlace.allIn(stretch);
      if (places.isEmpty()) {
        namedBefore.add(new Named(levelsIn(stretch.tokens()), List.of(new NotUnderstood())));
        references.add(
            new Reference(
                from,
                lineStart + stretch.start(),
                line.substring(stretch.start(), stretch.end()),
                new NotUnderstood()));
      }
      for (var place : places.orElse(List.of())) {
        var text = line.substring(place.start(), place.end());
        var targets = targets(place, source);
        namedBefore.add(new Named(levelsIn(place.tokens()), targets));
        targets.forEach(
            target -> references.add(new Reference(from, lineStart + place.start(), text, target)));
        rememberActs(line.substring(actsRead, place.end()));
        actsRead = place.end();
      }
    }
    rememberActs(line.substring(actsRead));
    return references;
  }

  private void rememberActs(String text) {
    ACT.matcher(text).results().forEach(act -> actsBefore.add(act.group()));
  }

  private List<ReferenceTarget> targets(NamedPlace place, Source source) {
    var targets =
        place
            .act()
            .filter(act -> !act.is(TokenType.THIS_ACT))
            .map(act -> inNamedAct(act, place, source))
            .orElseGet(() -> inThisAct(place, source));
    return targets.isEmpty() ? List.of(new NotUnderstood()) : targets;
  }

  private List<ReferenceTarget> inNamedAct(Token act, NamedPlace place, Source source) {
    if (act.text().startsWith("those")) {
      return List.of();
    }
    var name = nameOf(act, sentenceBefore(place, source.line()));
    if (name.isEmpty() || !standsAlone(place)) {
      return List.of();
    }
    return held.actNumbered(ActNumber.ofWritten(name.get()))
        .map(key -> resolved(place, ProvisionAddress.ofArticle(key, ""), source))
        .orElseGet(() ->
            List.of(
                new ToOutsideAct(
                    shortName(name.get()),
                    source.line().substring(place.start(), place.endBeforeAct()))));
  }

  private Optional<String> nameOf(Token act, String sentenceBefore) {
    if (act.is(TokenType.THEREOF)) {
      return lastNamedInTheSentence(sentenceBefore);
    }
    return act.is(TokenType.THAT_ACT) ? lastActLike(act.text()) : Optional.of(act.text());
  }

  private static String sentenceBefore(NamedPlace place, String line) {
    var start =
        SENTENCE_END
            .matcher(line)
            .results()
            .map(MatchResult::end)
            .filter(end -> end <= place.start())
            .reduce(0, Math::max);
    return line.substring(start, place.start());
  }

  private static Optional<String> lastNamedInTheSentence(String sentence) {
    return ANY_LAW_NAMED
        .matcher(sentence)
        .results()
        .map(MatchResult::group)
        .reduce((earlier, later) -> later)
        .filter(ONE_NUMBERED_ACT.asMatchPredicate());
  }

  private static boolean standsAlone(NamedPlace place) {
    return place.names(TokenType.ARTICLE)
        || place.names(TokenType.TITLE)
        || place.names(TokenType.ANNEX);
  }

  private static String shortName(String act) {
    return act.replaceFirst("^(?:(?:Council|Commission|Delegated|Implementing) )+", "")
        .replaceFirst("(Regulation|Directive|Decision)s", "$1");
  }

  private Optional<String> lastActLike(String that) {
    return actsBefore.reversed().stream()
        .filter(act -> ActNumber.kindIn(act) == ActNumber.kindIn(that))
        .findFirst();
  }

  private List<ReferenceTarget> inThisAct(NamedPlace place, Source source) {
    if (place.that().isPresent()) {
      return fromTheLastNamed(place, place.that().get(), source);
    }
    return source.isOfAnotherLaw(place) ? List.of() : resolved(place, source.address(), source);
  }

  private List<ReferenceTarget> resolved(NamedPlace place, ProvisionAddress from, Source source) {
    if (place.names(TokenType.ANNEX)) {
      return annexes(place, from, source);
    }
    if (place.names(TokenType.THIS_DIVISION)
        || place.names(TokenType.TITLE)
        || place.names(TokenType.CHAPTER)) {
      return divisions(place, from);
    }
    if (place.names(TokenType.SECTION)) {
      return List.of();
    }
    var reached = below(place, startOf(place, from));
    return provisions(isBarePoint(place) ? orBeside(from, place, reached) : reached);
  }

  private static boolean isBarePoint(NamedPlace place) {
    return place.names(TokenType.POINT)
        && !place.names(TokenType.PARAGRAPH)
        && !place.names(TokenType.ARTICLE);
  }

  private List<ProvisionAddress> orBeside(
      ProvisionAddress from, NamedPlace place, List<ProvisionAddress> inTheParagraph) {
    var beside = from.parent().map(parent -> below(place, List.of(parent))).orElse(List.of());
    if (inTheParagraph.isEmpty() || beside.equals(inTheParagraph)) {
      return beside;
    }
    return beside.isEmpty() ? inTheParagraph : List.of();
  }

  private static List<ReferenceTarget> provisions(List<ProvisionAddress> addresses) {
    return addresses.stream().<ReferenceTarget>map(ToProvision::new).toList();
  }

  private List<ProvisionAddress> startOf(NamedPlace place, ProvisionAddress from) {
    if (place.names(TokenType.ARTICLE)) {
      return listed(place.levels().get(TokenType.ARTICLE), number -> articleOf(from.act(), number));
    }
    if (from.article().isEmpty()) {
      return List.of();
    }
    var article = ProvisionAddress.ofArticle(from.act(), from.article());
    if (place.names(TokenType.PARAGRAPH) || from.labels().isEmpty()) {
      return List.of(article);
    }
    return List.of(isInAParagraph(from) ? article.child(from.labels().getFirst()) : article);
  }

  private boolean isInAParagraph(ProvisionAddress address) {
    return held.isParagraph(
        ProvisionAddress.ofArticle(address.act(), address.article())
            .child(address.labels().getFirst()));
  }

  private List<ProvisionAddress> below(NamedPlace place, List<ProvisionAddress> start) {
    var reached = start;
    for (var level : List.of(TokenType.PARAGRAPH, TokenType.POINT)) {
      if (place.names(level)) {
        if (reached.size() != 1) {
          return List.of();
        }
        var above = reached.getFirst();
        var children =
            listed(place.levels().get(level), label -> Optional.of(childOf(above, label)));
        var areOfThisLevel = children.stream().allMatch(child -> isNamedAs(level, child));
        reached = areOfThisLevel ? children : List.of();
      }
    }
    return reached;
  }

  private boolean isNamedAs(TokenType level, ProvisionAddress named) {
    return level == TokenType.PARAGRAPH ? isInAParagraph(named) : !held.isParagraph(named);
  }

  private List<ProvisionAddress> listed(
      List<Token> items, Function<String, Optional<ProvisionAddress>> read) {
    var addresses = new ArrayList<ProvisionAddress>();
    var isRange = false;
    for (var item : items) {
      if (item.is(TokenType.TO)) {
        isRange = true;
      } else if (item.is(TokenType.NUMBER) || item.is(TokenType.LABELS)) {
        var address =
            item.is(TokenType.LABELS)
                ? besideTheLast(addresses, item, read)
                : read.apply(item.text());
        if (address.isEmpty() || !held.holds(address.get())) {
          return List.of();
        }
        if (isRange) {
          var range = held.between(addresses.getLast(), address.get());
          if (range.isEmpty()) {
            return List.of();
          }
          addresses.addAll(range.subList(1, range.size()));
        } else {
          addresses.add(address.get());
        }
        isRange = false;
      } else if (item.is(TokenType.ROMAN)) {
        return List.of();
      }
    }
    return List.copyOf(addresses);
  }

  private static Optional<ProvisionAddress> besideTheLast(
      List<ProvisionAddress> before,
      Token labels,
      Function<String, Optional<ProvisionAddress>> read) {
    var asWritten = read.apply(labels.text());
    if (before.isEmpty() || asWritten.isPresent()) {
      return asWritten;
    }
    return before.getLast().parent().map(parent -> childOf(parent, labels.text()));
  }

  private static Optional<ProvisionAddress> articleOf(String act, String number) {
    var labels = number.indexOf('(');
    if (labels == 0) {
      return Optional.empty();
    }
    return Optional.of(
        labels < 0
            ? ProvisionAddress.ofArticle(act, number)
            : childOf(
                ProvisionAddress.ofArticle(act, number.substring(0, labels)),
                number.substring(labels)));
  }

  private static ProvisionAddress childOf(ProvisionAddress above, String label) {
    if (!label.contains("(")) {
      return above.child(label);
    }
    var address =
        label.startsWith("(") ? above : above.child(label.substring(0, label.indexOf('(')));
    for (var part : LABEL.matcher(label).results().toList()) {
      address = address.child(part.group(1));
    }
    return address;
  }

  private List<ReferenceTarget> annexes(NamedPlace place, ProvisionAddress from, Source source) {
    if (!from.equals(source.address())) {
      return List.of();
    }
    var items = place.levels().get(TokenType.ANNEX);
    if (items.stream().anyMatch(item -> item.is(TokenType.TO))) {
      var range = source.line().substring(items.getFirst().start(), items.getLast().end());
      return List.of(new ToAnnex("Annexes " + range));
    }
    return items.stream()
        .filter(item -> item.is(TokenType.ROMAN))
        .<ReferenceTarget>map(item -> new ToAnnex("Annex " + item.text()))
        .toList();
  }

  private List<ReferenceTarget> divisions(NamedPlace place, ProvisionAddress from) {
    var names =
        place.names(TokenType.CHAPTER)
            ? titleOf(place, from)
                .map(title -> chapters(place, title, from.act()))
                .orElse(List.of())
            : titles(place, from);
    return names.stream().<ReferenceTarget>map(name -> new ToDivision(from.act(), name)).toList();
  }

  private Optional<String> titleOf(NamedPlace place, ProvisionAddress from) {
    if (!place.names(TokenType.TITLE)) {
      return held.titleOf(from);
    }
    var titles = titles(place, from);
    return titles.size() == 1 ? Optional.of(titles.getFirst()) : Optional.empty();
  }

  private List<String> titles(NamedPlace place, ProvisionAddress from) {
    if (place.names(TokenType.THIS_DIVISION)) {
      var isTitle = place.levels().get(TokenType.THIS_DIVISION).getFirst().text().endsWith("Title");
      return (isTitle ? held.titleOf(from) : held.chapterOf(from)).stream().toList();
    }
    return named(
        place.levels().get(TokenType.TITLE), "Title ", from.act(), name -> !name.contains(","));
  }

  private List<String> chapters(NamedPlace place, String title, String act) {
    var start = title + ", Chapter ";
    return named(place.levels().get(TokenType.CHAPTER), start, act, name -> name.startsWith(start));
  }

  private List<String> named(
      List<Token> items, String start, String act, Predicate<String> isOfThisLevel) {
    var all = held.divisionsOf(act).stream().filter(isOfThisLevel).toList();
    var names = new ArrayList<String>();
    var isRange = false;
    for (var item : items) {
      if (item.is(TokenType.TO)) {
        isRange = true;
      } else if (item.is(TokenType.ROMAN) || item.is(TokenType.NUMBER)) {
        var place = all.indexOf(start + item.text());
        var from = isRange ? all.indexOf(names.getLast()) + 1 : place;
        if (place < 0 || from > place) {
          return List.of();
        }
        names.addAll(all.subList(from, place + 1));
        isRange = false;
      }
    }
    return List.copyOf(names);
  }

  private List<ReferenceTarget> fromTheLastNamed(NamedPlace place, Token that, Source source) {
    var level = levelOf(that);
    var last = namedBefore.reversed().stream().filter(named -> reaches(named, level)).findFirst();
    if (last.isEmpty()) {
      return List.of();
    }
    if (last.get().targets().getFirst() instanceof ToOutsideAct(var act, var there)) {
      return outsideArticle(there, level).stream()
          .<ReferenceTarget>map(
              cut -> new ToOutsideAct(act, outsidePlace(place, that, cut, source)))
          .toList();
    }
    var named =
        last.get().targets().stream().flatMap(target -> cutTo(level, target)).distinct().toList();
    if (named.isEmpty() || (named.size() > 1 && !that.text().startsWith("those"))) {
      return List.of();
    }
    return provisions(below(place, named));
  }

  private static String outsidePlace(NamedPlace place, Token that, String there, Source source) {
    return place.tokens().getFirst().equals(that)
        ? there
        : source.line().substring(place.start(), that.start()) + there;
  }

  private static TokenType levelOf(Token that) {
    if (that.text().contains("Article")) {
      return TokenType.ARTICLE;
    }
    return that.text().contains("paragraph") ? TokenType.PARAGRAPH : TokenType.POINT;
  }

  private static Optional<String> outsideArticle(String place, TokenType level) {
    var article = ONE_OUTSIDE_ARTICLE.matcher(place);
    if (MORE_THAN_ONE.matcher(place).find() || !article.matches()) {
      return Optional.empty();
    }
    return switch (level) {
      case ARTICLE -> Optional.of(articleIn(article.group("article")));
      case PARAGRAPH ->
          Optional.ofNullable(article.group("paragraph"))
              .map(paragraph -> articleIn(article.group("article")) + paragraph);
      default -> Optional.of(place);
    };
  }

  private static String articleIn(String place) {
    return place.substring(place.lastIndexOf("Article"));
  }

  private static Set<TokenType> levelsIn(List<Token> tokens) {
    var levels = EnumSet.noneOf(TokenType.class);
    tokens.forEach(token -> levels.add(token.type()));
    if (levels.contains(TokenType.ARTICLE) && namesALabelBehindANumber(tokens)) {
      levels.add(TokenType.PARAGRAPH);
    }
    if (levels.contains(TokenType.PARAGRAPH)
        && !levels.contains(TokenType.ARTICLE)
        && namesALabelBehindANumber(tokens)) {
      levels.add(TokenType.POINT);
    }
    return levels;
  }

  private static boolean namesALabelBehindANumber(List<Token> tokens) {
    return tokens.stream()
        .anyMatch(token -> token.is(TokenType.NUMBER) && token.text().contains("("));
  }

  private static boolean reaches(Named named, TokenType level) {
    var namesAParagraph =
        named.targets().stream()
            .anyMatch(target ->
                target instanceof ToProvision(var address) && !address.labels().isEmpty());
    return named.levels().contains(level) || (level == TokenType.PARAGRAPH && namesAParagraph);
  }

  private static Stream<ProvisionAddress> cutTo(TokenType level, ReferenceTarget target) {
    if (!(target instanceof ToProvision(var address))) {
      return Stream.empty();
    }
    return switch (level) {
      case ARTICLE -> Stream.of(ProvisionAddress.ofArticle(address.act(), address.article()));
      case PARAGRAPH ->
          address.labels().isEmpty()
              ? Stream.empty()
              : Stream.of(
                  ProvisionAddress.ofArticle(address.act(), address.article())
                      .child(address.labels().getFirst()));
      default -> Stream.of(address);
    };
  }
}
