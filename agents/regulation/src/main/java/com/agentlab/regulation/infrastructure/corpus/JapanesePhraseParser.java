package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Bracket;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.InArticle;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.InDivision;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Law;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Link;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Member;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Places;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Step;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Way;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RequiredArgsConstructor
class JapanesePhraseParser {

  private static final List<String> COUNTS =
      List.of("two", "three", "four", "five", "six", "seven", "eight", "nine", "ten");
  private static final String DIVISION =
      "\\b(?<division>(?:[Tt]his|that|[Pp]receding|[Ff]ollowing) (?:Chapter|Section)(?! [IVXLC\\d]+\\b)"
          + "|(?:Chapter [IVXLC]+(?:-\\d+)*|(?:Sub)?[Ss]ection \\d+)(?:, (?:Subs|S)ection \\d+)*"
          + "(?: of (?:the )?that Chapter)?)\\b";
  private static final String BY_NUMBER =
      "\\b(?:(?:[Aa]rticle(?<articles>s?) (?<article>\\d+(?:-\\d+)*)\\b)"
          + "|(?<word>[Pp]aragraph|[Ii]tem)s? \\((?<label>[0-9a-z]+)\\))";
  private static final String BY_POSITION =
      "\\b(?![Ff]ollowing (?:items|paragraphs|Articles)\\b)"
          + "(?![Tt]hat (?:[Aa]rticle \\d|(?:[Pp]aragraph|[Ii]tem) \\((?:\\d+|[a-z]|[ivxl]+)\\)))"
          + "(?<way>[Pp]receding|[Ff]ollowing|[Tt]hat|[Tt]hose) "
          + "(?:(?<count>%s) )?(?<level>[Aa]rticle|[Pp]aragraph|[Ii]tem)(?<many>s?)\\b"
              .formatted(String.join("|", COUNTS));
  private static final String SLIP = "\\b(?<slip>Article, paragraph \\d+(?:-\\d+)* \\(\\d+\\))";
  private static final String PLACE =
      "(?:%s|%s|%s|%s)".formatted(DIVISION, BY_NUMBER, BY_POSITION, SLIP);
  private static final Pattern START =
      Pattern.compile("%s|%s".formatted(PLACE, JapaneseLawName.FORM));
  private static final Pattern STEP = Pattern.compile(PLACE);
  private static final Pattern BARE = Pattern.compile("\\((?<label>[0-9a-z]+)\\)");
  private static final Pattern BARE_ARTICLE =
      Pattern.compile("(?<article>\\d+(?:-\\d+)*)\\b(?! (?!(?:as|is|has|was|does)\\b)\\w+s\\b)");
  private static final Pattern THIS =
      Pattern.compile("this (?<level>[Aa]rticle|[Pp]aragraph|[Ii]tem)\\b");
  private static final String PART =
      "(?:(?:(?:any|each|either|one) of )?(?:the )?"
          + "(?:items|provisions|proviso|main clause|(?:first|second|latter) (?:sentence|part)) (?:of|to) )?"
          + "(?:the )?";
  private static final Pattern JOINED =
      Pattern.compile("(?:(?<through> through )|,? (?:and|or) |, )" + PART);
  private static final Pattern OWNED = Pattern.compile(" of " + PART);
  private static final Pattern ABOUT_THE_PLACE_BEFORE =
      Pattern.compile("(?:excluding|limited to) (?:the part pertaining to )?" + PART);
  private static final Pattern APPLIED_THROUGH =
      Pattern.compile("as applied mutatis mutandis pursuant to (?:the provisions of )?(?:the )?$");
  private static final String FIRST_ITEM = "(i)";
  private static final Pattern ROMAN = Pattern.compile("[ivxl]+");

  private final String text;

  List<JapanesePhrase> phrases() {
    return phrases(0, text.length());
  }

  private List<JapanesePhrase> phrases(int from, int to) {
    var phrases = new ArrayList<JapanesePhrase>();
    var start = START.matcher(text).region(from, to).useTransparentBounds(true);
    var at = from;
    while (start.region(at, to).find()) {
      if (start.group("law") != null || start.group("order") != null) {
        var name = start.group("law") != null ? start.group("law") : start.group("order");
        phrases.add(new Law(JapaneseLawName.startingAt(name, start.start(), start.end(), text)));
        at = start.end();
      } else {
        var group = new Group(start.start());
        phrases.add(group.read());
        at = group.at;
      }
    }
    return phrases;
  }

  private int closing(int open) {
    var depth = 0;
    for (var at = open; at < text.length(); at++) {
      if (text.charAt(at) == '(') {
        depth++;
      } else if (text.charAt(at) == ')' && --depth == 0) {
        return at;
      }
    }
    return text.length();
  }

  private Optional<Step> stepAt(int at) {
    var step = matcherAt(STEP, at);
    if (!step.lookingAt() || step.group("division") != null || step.group("slip") != null) {
      return Optional.empty();
    }
    if (step.group("article") != null) {
      return Optional.of(
          numbered(JapanesePlaceLevel.ARTICLE, step.group("article"), step.start(), step.end()));
    }
    if (step.group("label") != null) {
      return Optional.of(
          numbered(
              JapanesePlaceLevel.ofWord(step.group("word")),
              step.group("label"),
              step.start(),
              step.end()));
    }
    return Optional.of(byPosition(step));
  }

  private static Step byPosition(Matcher step) {
    var isMany = !step.group("many").isEmpty();
    var way =
        switch (step.group("way").toLowerCase(Locale.ROOT)) {
          case "preceding" -> Way.PRECEDING;
          case "following" -> Way.FOLLOWING;
          case "that" -> Way.THAT;
          default -> Way.THOSE;
        };
    var one = isMany ? 0 : 1;
    var count = step.group("count") == null ? one : COUNTS.indexOf(step.group("count")) + 2;
    return new Step(
        JapanesePlaceLevel.ofWord(step.group("level")), way, "", count, step.start(), step.end());
  }

  private static Step numbered(JapanesePlaceLevel level, String label, int start, int end) {
    return new Step(level, Way.NUMBER, label, 1, start, end);
  }

  private Matcher matcherAt(Pattern pattern, int at) {
    return pattern.matcher(text).region(at, text.length()).useTransparentBounds(true);
  }

  private final class Group {

    private final int start;
    private final List<Member> members = new ArrayList<>();
    private boolean listsArticles;
    private int at;

    private Group(int start) {
      this.start = start;
      this.at = start;
    }

    private Places read() {
      var isRead = readMember(Link.FIRST);
      Optional<JapaneseLawName> law = Optional.empty();
      while (isRead) {
        readOwner();
        readBrackets();
        law = JapaneseLawName.behind(at, text);
        isRead = law.isEmpty() && readNext();
      }
      law.ifPresent(name -> at = name.end());
      var before = text.substring(0, start);
      return new Places(members, law.orElse(null), APPLIED_THROUGH.matcher(before).find());
    }

    private boolean readNext() {
      var joined = matcherAt(JOINED, at);
      if (!joined.lookingAt()) {
        return false;
      }
      var end = at;
      at = joined.end();
      var link = joined.group("through") == null ? Link.NEXT : Link.THROUGH;
      if (readMember(link) || readBare(link)) {
        return true;
      }
      at = end;
      return false;
    }

    private boolean readMember(Link link) {
      var place = matcherAt(STEP, at);
      if (!place.lookingAt()) {
        return false;
      }
      if (place.group("division") != null || place.group("slip") != null) {
        members.add(new InDivision(place.group(), link, place.start(), place.end(), null));
        at = place.end();
        return true;
      }
      listsArticles = "s".equals(place.group("articles"));
      readSteps(stepAt(at).orElseThrow(), link, link != Link.THROUGH);
      return true;
    }

    private void readSteps(Step first, Link link, boolean opens) {
      var steps = chainFrom(first);
      at = steps.getLast().end();
      members.add(new InArticle(steps, link, opens, at, null, null));
    }

    private boolean readBare(Link link) {
      if (!(members.getLast() instanceof InArticle last)) {
        return false;
      }
      var opens = last.itsBracket().isPresent() && link != Link.THROUGH;
      var article = matcherAt(BARE_ARTICLE, at);
      if (listsArticles
          && last.steps().getLast().level() == JapanesePlaceLevel.ARTICLE
          && article.lookingAt()) {
        readSteps(
            numbered(JapanesePlaceLevel.ARTICLE, article.group("article"), at, article.end()),
            link,
            opens);
        return true;
      }
      var bare = bareAt(at, last.steps().getLast().level());
      bare.ifPresent(step -> readSteps(step, link, opens));
      return bare.isPresent();
    }

    private void readOwner() {
      if (!(members.getLast() instanceof InArticle)) {
        return;
      }
      var owned = matcherAt(OWNED, at);
      if (!owned.lookingAt()) {
        return;
      }
      ownerAt(owned.end())
          .filter(this::canOwnTheLast)
          .ifPresent(owner -> {
            at = owner.end();
            bind(owner);
          });
    }

    private boolean canOwnTheLast(InArticle owner) {
      return members.getLast() instanceof InArticle last
          && last.steps().getLast().level().compareTo(owner.steps().getLast().level()) > 0;
    }

    private Optional<InArticle> ownerAt(int from) {
      var self = matcherAt(THIS, from);
      var first =
          self.lookingAt()
              ? Optional.of(
                  new Step(
                      JapanesePlaceLevel.ofWord(self.group("level")),
                      Way.THIS,
                      "",
                      1,
                      from,
                      self.end()))
              : stepAt(from);
      return first.map(step -> {
        var steps = chainFrom(step);
        var end = steps.getLast().end();
        var next = matcherAt(OWNED, end);
        var above = next.lookingAt() ? ownerAt(next.end()) : Optional.<InArticle>empty();
        return new InArticle(
            steps,
            Link.FIRST,
            true,
            above.map(InArticle::end).orElse(end),
            above.orElse(null),
            null);
      });
    }

    private void bind(InArticle owner) {
      var level = owner.steps().getLast().level();
      var end = owner.end();
      var index = members.size() - 1;
      while (index >= 0
          && members.get(index) instanceof InArticle member
          && member.itsOwner().isEmpty()
          && countAtOrAbove(member, level) == 0) {
        members.set(
            index,
            member.opensAReference() || isOwned(index - 1)
                ? member.ownedBy(owner, end)
                : member.endingAt(end));
        end = index == 0 ? 0 : members.get(index - 1).end();
        index--;
      }
      var isInsideAReference =
          index == members.size() - 1 || (index >= 0 && !members.get(index + 1).opensAReference());
      if (isInsideAReference
          && members.get(index) instanceof InArticle member
          && countAtOrAbove(member, level) > 0
          && countAtOrAbove(member, level) < member.steps().size()) {
        var above = countAtOrAbove(member, level);
        members.set(index, member.from(above).ownedBy(owner, end));
        members.add(index, member.upTo(above));
      }
    }

    private boolean isOwned(int index) {
      return index >= 0
          && members.get(index) instanceof InArticle member
          && member.itsOwner().isPresent();
    }

    private void readBrackets() {
      while (text.startsWith(" (", at)) {
        var close = closing(at + 1);
        var about = matcherAt(ABOUT_THE_PLACE_BEFORE, at + 2);
        var phrases = phrases(at + 2, close);
        var isAbout = about.lookingAt() && startsAt(phrases, about.end());
        var bracket = new Bracket(merged(phrases), isAbout);
        members.set(members.size() - 1, members.getLast().followedBy(bracket));
        at = Math.min(close + 1, text.length());
      }
    }

    private List<JapanesePhrase> merged(List<JapanesePhrase> phrases) {
      var all = new ArrayList<JapanesePhrase>();
      members.getLast().itsBracket().ifPresent(bracket -> all.addAll(bracket.phrases()));
      all.addAll(phrases);
      return all;
    }
  }

  private static boolean startsAt(List<JapanesePhrase> phrases, int start) {
    return !phrases.isEmpty()
        && phrases.getFirst() instanceof Places(var members, _, _)
        && members.getFirst().start() == start;
  }

  private static int countAtOrAbove(InArticle member, JapanesePlaceLevel level) {
    return (int) member.steps().stream().filter(step -> step.level().compareTo(level) <= 0).count();
  }

  private List<Step> chainFrom(Step first) {
    var steps = new ArrayList<>(List.of(first));
    var next = nextBelow(first);
    while (next.isPresent()) {
      steps.add(next.get());
      next = nextBelow(next.get());
    }
    return steps;
  }

  private Optional<Step> nextBelow(Step above) {
    if (above.way() != Way.NUMBER) {
      return Optional.empty();
    }
    var end = above.end();
    var isBehindAComma = text.startsWith(", ", end);
    var isFirstSubItem =
        above.level() == JapanesePlaceLevel.ITEM && text.startsWith(FIRST_ITEM, end + 2);
    var last = isFirstSubItem ? JapanesePlaceLevel.SUB_ITEM : above.level();
    var next =
        isBehindAComma
            ? stepAt(end + 2)
                .filter(step -> step.way() == Way.NUMBER)
                .or(() -> bareAt(end + 2, last))
            : bareAt(end + 1, above.level())
                .filter(
                    _ -> text.startsWith(" ", end) && above.level() == JapanesePlaceLevel.ARTICLE);
    return next.filter(step -> step.level().compareTo(above.level()) > 0);
  }

  private Optional<Step> bareAt(int at, JapanesePlaceLevel last) {
    var bare = matcherAt(BARE, Math.min(at, text.length()));
    return bare.lookingAt()
        ? Optional.of(
            numbered(levelOf(bare.group("label"), last), bare.group("label"), at, bare.end()))
        : Optional.empty();
  }

  private static JapanesePlaceLevel levelOf(String label, JapanesePlaceLevel last) {
    if (Character.isDigit(label.charAt(0))) {
      return JapanesePlaceLevel.PARAGRAPH;
    }
    return last != JapanesePlaceLevel.SUB_ITEM && ROMAN.matcher(label).matches()
        ? JapanesePlaceLevel.ITEM
        : JapanesePlaceLevel.SUB_ITEM;
  }
}
