package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;
import com.agentlab.regulation.infrastructure.corpus.Antecedents.Named;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Bracket;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.InArticle;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.InDivision;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Law;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Link;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Member;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Places;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Step;
import com.agentlab.regulation.infrastructure.corpus.JapanesePhrase.Way;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

class JapaneseOwnText {

  private static final Pattern ROW_OF_A_TABLE = Pattern.compile("\\bRow of $");
  private static final String THAT_CHAPTER = "that Chapter";

  private final Provision provision;
  private final String shortName;
  private final JapanesePlaces places;
  private final JapanesePlace standing;
  private final String text;
  private final List<Reference> found = new ArrayList<>();
  private String lastLaw = "";

  JapaneseOwnText(Provision provision, String shortName, JapanesePlaces places) {
    this.provision = provision;
    this.shortName = shortName;
    this.places = places;
    this.standing = JapanesePlaces.placeOf(provision.address());
    this.text = provision.ownText();
  }

  List<Reference> references() {
    var parts = JapaneseTextParts.of(text);
    new Reading(JapanesePlace.THIS_ACT, new Antecedents(null)).read(phrasesOf(parts.prose()));
    var lawOfTheTable =
        Optional.ofNullable(parts.lawOfTheTable())
            .map(this::ownOrOther)
            .orElse(JapanesePlace.THIS_ACT);
    new Reading(lawOfTheTable, new Antecedents(null)).read(phrasesOf(parts.firstColumn()));
    phrasesOf(parts.replacementWording()).forEach(this::notUnderstood);
    return found.stream().sorted(Comparator.comparingInt(Reference::position)).toList();
  }

  private static List<JapanesePhrase> phrasesOf(String part) {
    return new JapanesePhraseParser(part).phrases();
  }

  private void notUnderstood(JapanesePhrase phrase) {
    switch (phrase) {
      case Law(var name) -> add(name);
      case Places group ->
          references(group)
              .forEach(members -> {
                add(members, group, List.of());
                members.forEach(member ->
                    member
                        .itsBracket()
                        .ifPresent(bracket -> bracket.phrases().forEach(this::notUnderstood)));
              });
    }
  }

  private void add(JapaneseLawName law) {
    if (law.isUnknown()) {
      add(law.start(), law.end(), List.of(new NotUnderstood()));
    } else if (!ownOrOther(law.name()).equals(JapanesePlace.THIS_ACT)) {
      add(law.start(), law.end(), List.of(new ToOutsideAct(law.name(), "")));
    }
  }

  private static List<List<Member>> references(Places group) {
    var references = new ArrayList<List<Member>>();
    for (var member : group.members()) {
      if (member.opensAReference() || references.isEmpty()) {
        references.add(new ArrayList<>());
      }
      references.getLast().add(member);
    }
    return references;
  }

  private void add(List<? extends Member> members, Places group, List<ReferenceTarget> targets) {
    var last = members.getLast();
    var isBehindTheGroup =
        last.start() == group.members().getLast().start() && last.itsBracket().isEmpty();
    var end =
        group.itsLaw().filter(_ -> isBehindTheGroup).map(JapaneseLawName::end).orElse(last.end());
    add(
        members.getFirst().start(),
        end,
        targets.isEmpty() ? List.of(new NotUnderstood()) : targets);
  }

  private void add(int start, int end, List<ReferenceTarget> targets) {
    targets.stream()
        .map(
            target -> new Reference(provision.address(), start, text.substring(start, end), target))
        .forEach(found::add);
  }

  private String ownOrOther(String law) {
    return law.equals(shortName) ? JapanesePlace.THIS_ACT : law;
  }

  private final class Reading {

    private final String law;
    private final Antecedents antecedents;

    private Reading(String law, Antecedents antecedents) {
      this.law = law;
      this.antecedents = antecedents;
    }

    private void read(List<JapanesePhrase> phrases) {
      phrases.forEach(phrase -> read(phrase, null));
    }

    private void read(JapanesePhrase phrase, @Nullable JapanesePlace before) {
      switch (phrase) {
        case Law(var name) -> {
          if (!name.isAnOrder()) {
            lastLaw = ownOrOther(name.name());
          }
          add(name);
        }
        case Places group -> {
          if (ROW_OF_A_TABLE
              .matcher(text.substring(0, group.members().getFirst().start()))
              .find()) {
            notUnderstood(group);
          } else {
            new GroupReading(this, group, before).read();
          }
        }
      }
    }
  }

  private final class GroupReading {

    private final Reading reading;
    private final Places group;
    private final @Nullable JapanesePlace before;
    private final @Nullable String law;
    private @Nullable Named previous;
    private boolean isEndingARange;

    private GroupReading(Reading reading, Places group, @Nullable JapanesePlace before) {
      this.reading = reading;
      this.group = group;
      this.before = before;
      this.law = group.itsLaw().map(name -> lawNamed(name.name())).orElse(null);
    }

    private String lawNamed(String name) {
      if (name.equals(JapaneseLawName.THAT_ACT)) {
        return lastNamedBefore().orElse(lastLaw);
      }
      return ownOrOther(name);
    }

    private Optional<String> lastNamedBefore() {
      return group.members().stream()
          .flatMap(member -> member.itsBracket().stream())
          .flatMap(bracket -> bracket.phrases().stream())
          .flatMap(phrase ->
              switch (phrase) {
                case Law(var name) -> Stream.of(name);
                case Places places -> places.itsLaw().stream();
              })
          .filter(name -> !name.isThatAct() && !name.isAnOrder())
          .reduce((_, last) -> last)
          .map(name -> ownOrOther(name.name()));
    }

    private boolean isOfAnUnknownLaw() {
      return group.itsLaw().filter(name -> name.isThatAct() || name.isUnknown()).isPresent()
          && lawOfTheGroup().equals(JapanesePlace.THIS_ACT);
    }

    private void read() {
      for (var members : references(group)) {
        if (members.getFirst() instanceof InDivision division) {
          readDivision(division);
        } else {
          readPlaces(members.stream().map(InArticle.class::cast).toList());
        }
      }
      if (group.itsLaw().filter(name -> !name.isAnOrder()).isPresent()) {
        lastLaw = lawOfTheGroup();
      }
    }

    private void readDivision(InDivision division) {
      var words = division.words();
      Optional<ReferenceTarget> target =
          lawOfTheGroup().equals(JapanesePlace.THIS_ACT)
              ? divisionNamed(words).map(named -> new ToDivision(named.act(), named.name()))
              : Optional.of(new ToOutsideAct(lawOfTheGroup(), words));
      add(List.of(division), group, target.filter(_ -> !isOfAnUnknownLaw()).stream().toList());
      division.itsBracket().ifPresent(bracket -> readBracket(bracket, null));
      previous = null;
    }

    private Optional<Division> divisionNamed(String words) {
      if (words.startsWith("Section ")) {
        return places
            .chapterOf(standing)
            .flatMap(chapter -> places.division(chapter.name() + ", " + words));
      }
      return switch (words.toLowerCase(Locale.ROOT)) {
        case "this chapter" -> places.chapterOf(standing);
        case "this section" -> places.sectionOf(standing);
        case "preceding chapter" ->
            places.chapterOf(standing).flatMap(here -> places.beside(here, -1));
        case "following chapter" ->
            places.chapterOf(standing).flatMap(here -> places.beside(here, 1));
        case "preceding section" ->
            places.sectionOf(standing).flatMap(here -> places.beside(here, -1));
        case "following section" ->
            places.sectionOf(standing).flatMap(here -> places.beside(here, 1));
        default -> words.equals(THAT_CHAPTER) ? Optional.empty() : places.division(words);
      };
    }

    private String lawOfTheGroup() {
      return law == null ? reading.law : law;
    }

    private void readPlaces(List<InArticle> members) {
      var targets = new ArrayList<ReferenceTarget>();
      var named = new ArrayList<Named>();
      var isWhole = !isOfAnUnknownLaw();
      var fronts = new ArrayList<Optional<JapanesePlace>>();
      @Nullable Named last = null;
      for (var member : members) {
        isEndingARange = member.link() == Link.THROUGH;
        var read = read(member);
        var into =
            member.link() == Link.THROUGH && !targets.isEmpty()
                ? range(targets, last, read)
                : targetsOf(read);
        isWhole = isWhole && !into.isEmpty();
        targets.addAll(into);
        if (member.link() == Link.THROUGH && last != null) {
          named.addAll(behind(last, read));
        } else {
          named.addAll(read);
        }
        last = read.size() == 1 ? read.getFirst() : null;
        fronts.add(Optional.ofNullable(last).map(Named::place));
        previous = last;
      }
      if (members.stream().anyMatch(member -> member.itsOwner().isPresent())) {
        previous = null;
      }
      add(members, group, isWhole ? targets : List.of());
      if (!group.isAppliedThrough()) {
        if (isWhole) {
          reading.antecedents.add(named);
        } else {
          reading.antecedents.addUnread(levelsOf(members));
        }
      }
      for (var index = 0; index < members.size(); index++) {
        var front = fronts.get(index).filter(_ -> !isOfAnUnknownLaw()).orElse(null);
        members.get(index).itsBracket().ifPresent(bracket -> readBracketOfAPlace(bracket, front));
      }
    }

    private static Set<JapanesePlaceLevel> levelsOf(List<InArticle> members) {
      return members.stream()
          .flatMap(member ->
              Stream.iterate(
                  Optional.of(member),
                  Optional::isPresent,
                  one -> one.flatMap(InArticle::itsOwner)))
          .flatMap(Optional::stream)
          .flatMap(member -> member.steps().stream())
          .map(Step::level)
          .collect(Collectors.toUnmodifiableSet());
    }

    private void readBracketOfAPlace(Bracket bracket, @Nullable JapanesePlace front) {
      if (bracket.isAboutThePlaceBefore() && front == null) {
        bracket.phrases().forEach(JapaneseOwnText.this::notUnderstood);
      } else {
        readBracket(bracket, front);
      }
    }

    private void readBracket(Bracket bracket, @Nullable JapanesePlace front) {
      var inside =
          new Reading(
              bracket.isAboutThePlaceBefore() ? lawOfTheGroup() : JapanesePlace.THIS_ACT,
              new Antecedents(reading.antecedents));
      var about = bracket.isAboutThePlaceBefore() ? front : null;
      for (var index = 0; index < bracket.phrases().size(); index++) {
        inside.read(bracket.phrases().get(index), index == 0 ? about : null);
      }
    }

    private List<Named> behind(Named first, List<Named> read) {
      if (!first.place().isInThisAct()) {
        return read;
      }
      return read.stream()
          .flatMap(last -> placesBetween(first.place(), last.place()).stream().skip(1))
          .map(place -> new Named(place, first.from()))
          .toList();
    }

    private List<JapanesePlace> placesBetween(JapanesePlace from, JapanesePlace to) {
      return places
          .find(from)
          .flatMap(start -> places.find(to).map(end -> places.between(start, end)))
          .orElse(List.of());
    }

    private List<ReferenceTarget> range(
        List<ReferenceTarget> targets, @Nullable Named first, List<Named> read) {
      if (first == null || read.size() != 1) {
        return List.of();
      }
      var from = first.place();
      var to = read.getFirst().place();
      targets.removeLast();
      if (!from.isInThisAct()) {
        return List.of(new ToOutsideAct(from.law(), from.words() + " through " + to.words()));
      }
      return placesBetween(from, to).stream()
          .<ReferenceTarget>map(place -> new ToProvision(places.addressOf(place)))
          .toList();
    }

    private List<ReferenceTarget> targetsOf(List<Named> read) {
      var targets = read.stream().flatMap(named -> targetOf(named.place()).stream()).toList();
      return targets.size() == read.size() ? targets : List.of();
    }

    private Optional<ReferenceTarget> targetOf(JapanesePlace place) {
      return place.isInThisAct()
          ? places.find(place).map(places::addressOf).map(ToProvision::new)
          : Optional.of(new ToOutsideAct(place.law(), place.words()));
    }

    private List<Named> read(InArticle member) {
      var first = member.steps().getFirst();
      if (first.way() != Way.NUMBER) {
        return member.itsOwner().isPresent() ? List.of() : byPosition(first);
      }
      return baseOf(member, first.level())
          .map(base -> new Named(withSteps(base.place(), member), base.from()))
          .stream()
          .toList();
    }

    private static JapanesePlace withSteps(JapanesePlace base, InArticle member) {
      var place = base;
      for (var step : member.steps()) {
        place = place.with(step.level(), step.label());
      }
      return place;
    }

    private Optional<Named> baseOf(InArticle member, JapanesePlaceLevel level) {
      if (member.owner() != null) {
        var owner = read(member.owner());
        return owner.size() == 1 ? Optional.of(owner.getFirst()) : Optional.empty();
      }
      if (level == JapanesePlaceLevel.ARTICLE) {
        return Optional.of(new Named(JapanesePlace.in(lawOfTheGroup()), level));
      }
      if (previous != null && previous.place().names(level)) {
        return Optional.of(new Named(previous.place().above(level), previous.from()));
      }
      if (before != null) {
        return Optional.of(new Named(before.above(level), JapanesePlaceLevel.ARTICLE));
      }
      return Optional.of(new Named(standing.above(level), level))
          .filter(_ -> lawOfTheGroup().equals(JapanesePlace.THIS_ACT));
    }

    private List<Named> byPosition(Step step) {
      var level = step.level();
      if (step.way() == Way.THAT && isEndingARange && previous != null && previous.names(level)) {
        return List.of(new Named(previous.place().upTo(level), previous.from()));
      }
      if (step.way() == Way.THAT || step.way() == Way.THOSE) {
        return reading.antecedents.last(level, step.way() == Way.THOSE);
      }
      return standing.names(level)
          ? near(standing.upTo(level), step).stream().map(place -> new Named(place, level)).toList()
          : List.of();
    }

    private List<JapanesePlace> near(JapanesePlace here, Step step) {
      return switch (step.way()) {
        case FOLLOWING -> step.count() == 0 ? List.of() : places.after(here, step.count());
        case PRECEDING -> step.count() == 0 ? allBefore(here) : places.before(here, step.count());
        default -> List.of(here);
      };
    }

    private List<JapanesePlace> allBefore(JapanesePlace here) {
      return here.level() == JapanesePlaceLevel.ARTICLE ? List.of() : places.allBefore(here);
    }
  }
}
