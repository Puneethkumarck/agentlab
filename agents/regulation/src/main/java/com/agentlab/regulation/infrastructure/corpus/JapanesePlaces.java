package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

class JapanesePlaces {

  private final String act;
  private final List<Division> divisions;
  private final Map<JapanesePlace, List<String>> labelsBelow;

  JapanesePlaces(Act parsed) {
    this.act = parsed.details().key();
    this.divisions = parsed.structure().divisions();
    this.labelsBelow =
        parsed.provisions().stream()
            .map(Provision::address)
            .map(JapanesePlaces::placeOf)
            .collect(
                groupingBy(
                    place -> place.above(place.level()),
                    mapping(place -> place.label(place.level()), toList())));
  }

  static JapanesePlace placeOf(ProvisionAddress address) {
    return new JapanesePlace(
        JapanesePlace.THIS_ACT,
        Stream.concat(Stream.of(address.article()), address.labels().stream()).toList());
  }

  ProvisionAddress addressOf(JapanesePlace place) {
    return new ProvisionAddress(
        act, place.labels().getFirst(), place.labels().subList(1, place.labels().size()));
  }

  Optional<JapanesePlace> find(JapanesePlace named) {
    var place = named;
    var paragraphs = labelsBelow(named.upTo(JapanesePlaceLevel.ARTICLE));
    if (named.names(JapanesePlaceLevel.ITEM)
        && !named.names(JapanesePlaceLevel.PARAGRAPH)
        && paragraphs.size() == 1) {
      place =
          named
              .upTo(JapanesePlaceLevel.ARTICLE)
              .with(JapanesePlaceLevel.PARAGRAPH, paragraphs.getFirst())
              .with(JapanesePlaceLevel.ITEM, named.label(JapanesePlaceLevel.ITEM));
      if (named.names(JapanesePlaceLevel.SUB_ITEM)) {
        place = place.with(JapanesePlaceLevel.SUB_ITEM, named.label(JapanesePlaceLevel.SUB_ITEM));
      }
    }
    return Optional.of(place).filter(this::exists);
  }

  List<JapanesePlace> between(JapanesePlace first, JapanesePlace last) {
    var level = first.level();
    if (last.level().compareTo(level) < 0 || !first.above(level).equals(last.above(level))) {
      return List.of();
    }
    var siblings = siblingsOf(first);
    var from = siblings.indexOf(first);
    var to = siblings.indexOf(last.upTo(level));
    if (from > to) {
      return List.of();
    }
    if (last.level() == level) {
      return siblings.subList(from, to + 1);
    }
    var below = JapanesePlaceLevel.atDepth(level.depth() + 1);
    var inTheLast = between(last.with(below, labelsBelow(last.upTo(level)).getFirst()), last);
    return Stream.concat(siblings.subList(from, to).stream(), inTheLast.stream()).toList();
  }

  List<JapanesePlace> before(JapanesePlace place, int count) {
    var siblings = siblingsOf(place);
    var end = siblings.indexOf(place);
    return end < count ? List.of() : siblings.subList(end - count, end);
  }

  List<JapanesePlace> allBefore(JapanesePlace place) {
    var siblings = siblingsOf(place);
    return siblings.subList(0, siblings.indexOf(place));
  }

  List<JapanesePlace> after(JapanesePlace place, int count) {
    var siblings = siblingsOf(place);
    var start = siblings.indexOf(place) + 1;
    return start + count > siblings.size() ? List.of() : siblings.subList(start, start + count);
  }

  Optional<Division> division(String name) {
    return divisions.stream().filter(division -> division.name().equals(name)).findFirst();
  }

  Optional<Division> chapterOf(JapanesePlace place) {
    return divisionOf(place, false);
  }

  Optional<Division> sectionOf(JapanesePlace place) {
    return divisionOf(place, true);
  }

  Optional<Division> beside(Division here, int distance) {
    var alike = divisions.stream().filter(division -> isAlike(division, here)).toList();
    var place = alike.indexOf(here) + distance;
    return place < 0 || place >= alike.size() ? Optional.empty() : Optional.of(alike.get(place));
  }

  private static boolean isAlike(Division one, Division other) {
    return chapterIn(one).equals(chapterIn(other));
  }

  private static String chapterIn(Division division) {
    var section = division.name().indexOf(", ");
    return section < 0 ? "" : division.name().substring(0, section);
  }

  private Optional<Division> divisionOf(JapanesePlace place, boolean isSection) {
    return divisions.stream()
        .filter(division -> division.name().contains(", ") == isSection)
        .filter(division -> division.articles().contains(place.label(JapanesePlaceLevel.ARTICLE)))
        .findFirst();
  }

  private boolean exists(JapanesePlace place) {
    return labelsBelow(place.above(place.level())).contains(place.label(place.level()));
  }

  private List<JapanesePlace> siblingsOf(JapanesePlace place) {
    var above = place.above(place.level());
    return labelsBelow(above).stream().map(label -> above.with(place.level(), label)).toList();
  }

  private List<String> labelsBelow(JapanesePlace place) {
    return labelsBelow.getOrDefault(place, List.of());
  }
}
