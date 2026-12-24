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
import java.util.regex.Pattern;
import java.util.stream.Stream;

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
    new Reading(JapanesePlace.THIS_ACT, new Antecedents(Optional.empty()))
        .read(phrasesOf(parts.prose()));
    var lawOfTheTable = parts.lawOfTheTable().map(this::ownOrOther).orElse(JapanesePlace.THIS_ACT);
    new Reading(lawOfTheTable, new Antecedents(Optional.empty()))
        .read(phrasesOf(parts.firstColumn()));
    phrasesOf(parts.replacementWording()).forEach(this::notUnderstood);
    return found.stream().sorted(Comparator.comparingInt(Reference::position)).toList();
  }

  private static List<JapanesePhrase> phrasesOf(String part) {
    return new JapanesePhraseParser(part).phrases();
  }

  private void notUnderstood(JapanesePhrase phrase) {
    if (phrase instanceof Places group) {
      references(group)
          .forEach(members -> {
            add(members, group, List.of());
            members.forEach(member ->
                member
                    .bracket()
                    .ifPresent(bracket -> bracket.phrases().forEach(this::notUnderstood)));
          });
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
        last.start() == group.members().getLast().start() && last.bracket().isEmpty();
    var end =
        group.law().filter(_ -> isBehindTheGroup).map(JapaneseLawName::end).orElse(last.end());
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
      phrases.forEach(phrase -> read(phrase, Optional.empty()));
    }

    private void read(JapanesePhrase phrase, Optional<JapanesePlace> before) {
      switch (phrase) {
        case Law(var name) -> {
          lastLaw = ownOrOther(name.name());
          if (!lastLaw.equals(JapanesePlace.THIS_ACT)) {
            add(name.start(), name.end(), List.of(new ToOutsideAct(lastLaw, "")));
          }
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
    private final Optional<JapanesePlace> before;
    private final Optional<String> law;
    private Optional<Named> previous = Optional.empty();

    private GroupReading(Reading reading, Places group, Optional<JapanesePlace> before) {
      this.reading = reading;
      this.group = group;
      this.before = before;
      this.law = group.law().map(name -> lawNamed(name.name()));
    }

    private String lawNamed(String name) {
      if (name.equals(JapaneseLawName.THAT_ACT)) {
        return lastNamedBefore().orElse(lastLaw);
      }
      return ownOrOther(name);
    }

    private Optional<String> lastNamedBefore() {
      return group.members().stream()
          .flatMap(member -> member.bracket().stream())
          .flatMap(bracket -> bracket.phrases().stream())
          .flatMap(phrase ->
              switch (phrase) {
                case Law(var name) -> Stream.of(name.name());
                case Places(_, var behind, _) -> behind.map(JapaneseLawName::name).stream();
              })
          .filter(name -> !name.equals(JapaneseLawName.THAT_ACT))
          .reduce((_, last) -> last)
          .map(JapaneseOwnText.this::ownOrOther);
    }

    private boolean isOfAnUnknownLaw() {
      return group.law().filter(name -> name.name().equals(JapaneseLawName.THAT_ACT)).isPresent()
          && law.orElse("").isEmpty();
    }

    private void read() {
      for (var members : references(group)) {
        if (members.getFirst() instanceof InDivision division) {
          readDivision(division);
        } else {
          readPlaces(members.stream().map(InArticle.class::cast).toList());
        }
      }
      group.law().filter(_ -> !isOfAnUnknownLaw()).ifPresent(_ -> lastLaw = law.orElseThrow());
    }

    private void readDivision(InDivision division) {
      var words = division.words();
      Optional<ReferenceTarget> target =
          lawOfTheGroup().equals(JapanesePlace.THIS_ACT)
              ? divisionNamed(words).map(named -> new ToDivision(named.act(), named.name()))
              : Optional.of(new ToOutsideAct(lawOfTheGroup(), words));
      add(List.of(division), group, target.filter(_ -> !isOfAnUnknownLaw()).stream().toList());
      readBracket(division, Optional.empty());
      previous = Optional.empty();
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
        default -> words.equals(THAT_CHAPTER) ? Optional.empty() : places.division(words);
      };
    }

    private String lawOfTheGroup() {
      return law.orElse(reading.law);
    }

    private void readPlaces(List<InArticle> members) {
      var targets = new ArrayList<ReferenceTarget>();
      var named = new ArrayList<Named>();
      var isWhole = !isOfAnUnknownLaw();
      Optional<Named> last = Optional.empty();
      for (var member : members) {
        var read = read(member);
        var into =
            member.link() == Link.THROUGH && !targets.isEmpty()
                ? range(targets, last, read)
                : targetsOf(read);
        isWhole = isWhole && !into.isEmpty();
        targets.addAll(into);
        if (member.link() == Link.THROUGH && last.isPresent()) {
          named.addAll(behind(last.get(), read));
        } else {
          named.addAll(read);
        }
        last = read.size() == 1 ? Optional.of(read.getFirst()) : Optional.empty();
        previous = last;
      }
      if (members.stream().anyMatch(member -> member.owner().isPresent())) {
        previous = Optional.empty();
      }
      add(members, group, isWhole ? targets : List.of());
      if (isWhole && !group.isAppliedThrough()) {
        reading.antecedents.add(named);
      }
      var front = last.map(Named::place);
      members.forEach(member -> readBracket(member, front));
    }

    private void readBracket(Member member, Optional<JapanesePlace> front) {
      member.bracket().ifPresent(bracket -> readBracket(bracket, front));
    }

    private void readBracket(Bracket bracket, Optional<JapanesePlace> front) {
      var inside =
          new Reading(
              bracket.isAboutThePlaceBefore() ? lawOfTheGroup() : JapanesePlace.THIS_ACT,
              new Antecedents(Optional.of(reading.antecedents)));
      var about = front.filter(_ -> bracket.isAboutThePlaceBefore());
      for (var index = 0; index < bracket.phrases().size(); index++) {
        inside.read(bracket.phrases().get(index), index == 0 ? about : Optional.empty());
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
        List<ReferenceTarget> targets, Optional<Named> first, List<Named> read) {
      if (first.isEmpty() || read.size() != 1) {
        return List.of();
      }
      var from = first.get().place();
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
        return member.owner().isPresent() ? List.of() : byPosition(first);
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
      if (member.owner().isPresent()) {
        var owner = read(member.owner().get());
        return owner.size() == 1 ? Optional.of(owner.getFirst()) : Optional.empty();
      }
      if (level == JapanesePlaceLevel.ARTICLE) {
        return Optional.of(new Named(JapanesePlace.in(lawOfTheGroup()), level));
      }
      var isUnderTheOneBefore = previous.filter(named -> named.place().names(level)).isPresent();
      if (isUnderTheOneBefore) {
        return previous.map(named -> new Named(named.place().above(level), named.from()));
      }
      if (before.isPresent()) {
        return before.map(place -> new Named(place.above(level), JapanesePlaceLevel.ARTICLE));
      }
      return Optional.of(new Named(standing.above(level), level))
          .filter(_ -> lawOfTheGroup().equals(JapanesePlace.THIS_ACT));
    }

    private List<Named> byPosition(Step step) {
      var level = step.level();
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
