package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

class UsOwnText {

  private static final String CODE = "United States Code";
  private static final String GROUP =
      "%1$s(?:%2$s%1$s)*".formatted(UsPlaces.CHAIN, UsPlaces.JOINED);
  private static final String DIVISION =
      "\\b(?:(?:[Ss]ub)?(?:[Tt]itle|[Cc]hapter)|[Pp]art) (?:\\d+|[IVXLC]+)\\b(?!, (?:United|Code))";
  private static final Pattern START =
      Pattern.compile(
          "(?<place>(?<group>%1$s)|%2$s(?: of %2$s)*)|\\b(?:[Tt]he [A-Z]|[Tt]itle \\d|Public Law)"
              .formatted(GROUP, DIVISION));
  private static final Pattern CHAINS = Pattern.compile(UsPlaces.CHAIN);
  private static final Pattern LEADS_TO_A_LAW = Pattern.compile(" of | (?=the [A-Z])");
  private static final Pattern THIS =
      Pattern.compile(" of this (?<scope>Act|%s)\\b".formatted(UsPlaces.LEVEL));
  private static final Pattern SOMETHING_ELSE =
      Pattern.compile(" of (?:the (?:\\w+ )?\\w+|\\w+ \\w+)");

  private final UsProvision provision;
  private final String text;
  private final String shortName;
  private final UsPlaces places;
  private final List<Reference> found = new ArrayList<>();
  private int readUpTo;

  UsOwnText(UsProvision provision, String shortName, UsPlaces places) {
    this.provision = provision;
    this.text = provision.provision().ownText();
    this.shortName = shortName;
    this.places = places;
  }

  List<Reference> references() {
    var start = START.matcher(text);
    while (start.find(readUpTo)) {
      readUpTo = start.end();
      if (start.group("place") == null) {
        readALaw(start.start());
      } else {
        readAPlace(start);
      }
    }
    provision.links().stream()
        .filter(link -> found.stream().noneMatch(reference -> overlaps(reference, link)))
        .toList()
        .forEach(link ->
            outside(link.start(), link.end(), CODE, text.substring(link.start(), link.end())));
    return found.stream().sorted(Comparator.comparingInt(Reference::position)).toList();
  }

  private void readALaw(int start) {
    UsLawName.at(start, text)
        .filter(law -> law.isCited() || law.isATitle())
        .ifPresent(law -> outside(law.start(), law.end(), law.law(), law.placed("")));
  }

  private void readAPlace(Matcher place) {
    var law = lawBehind(place.end());
    if (law.isPresent()) {
      readUpTo = law.get().end();
      readAPlaceIn(law.get(), place);
    } else if (place.group("group") != null) {
      readAPlaceInThisLaw(place);
    }
  }

  private Optional<UsLawName> lawBehind(int end) {
    var leads = LEADS_TO_A_LAW.matcher(text).region(end, text.length()).useTransparentBounds(true);
    return leads.lookingAt() ? UsLawName.at(leads.end(), text) : Optional.empty();
  }

  private void readAPlaceIn(UsLawName law, Matcher place) {
    if (shortName.equals(law.law())) {
      chainsIn(place).forEach(chain -> add(chain, chain.end(), withinTheAct(chain.group())));
    } else if (law.isNamed()) {
      outside(place.start(), law.end(), law.law(), law.placed(place.group()));
    } else {
      notUnderstood(place.start(), law.end());
    }
  }

  private void readAPlaceInThisLaw(Matcher place) {
    var scope = THIS.matcher(text).region(place.end(), text.length());
    var other = SOMETHING_ELSE.matcher(text).region(place.end(), text.length());
    if (provision.amendsAnotherLaw()) {
      notUnderstood(place.start(), place.end());
    } else if (scope.lookingAt()) {
      var chains = chainsIn(place);
      chains.stream()
          .limit(chains.size() - 1L)
          .forEach(chain -> add(chain, chain.end(), places.namedBy(chain.group(), from())));
      var last = chains.getLast();
      add(last, scope.end(), within(scope.group("scope"), last.group()));
      readUpTo = scope.end();
    } else if (other.lookingAt()) {
      notUnderstood(place.start(), other.end());
      readUpTo = other.end();
    } else {
      chainsIn(place)
          .forEach(chain -> add(chain, chain.end(), places.namedBy(chain.group(), from())));
    }
  }

  private List<Chain> chainsIn(Matcher place) {
    return CHAINS
        .matcher(place.group())
        .results()
        .map(chain ->
            new Chain(chain.group(), place.start() + chain.start(), place.start() + chain.end()))
        .toList();
  }

  private List<ProvisionAddress> within(String scope, String chain) {
    return "Act".equals(scope) ? withinTheAct(chain) : places.namedBy(chain, from(), scope);
  }

  private List<ProvisionAddress> withinTheAct(String chain) {
    return UsPlaces.startsAtASection(chain) ? places.namedBy(chain, from()) : List.of();
  }

  private void add(Chain chain, int end, List<ProvisionAddress> named) {
    if (named.isEmpty()) {
      notUnderstood(chain.start(), end);
    }
    named.forEach(address -> add(chain.start(), end, new ToProvision(address)));
  }

  private void outside(int start, int end, String law, String place) {
    add(start, end, new ToOutsideAct(law, place));
  }

  private void notUnderstood(int start, int end) {
    add(start, end, new NotUnderstood());
  }

  private void add(int start, int end, ReferenceTarget target) {
    found.add(new Reference(from(), start, text.substring(start, end), target));
  }

  private ProvisionAddress from() {
    return provision.address();
  }

  private static boolean overlaps(Reference reference, UsProvision.Link link) {
    return reference.position() < link.end()
        && link.start() < reference.position() + reference.text().length();
  }

  private record Chain(String group, int start, int end) {}
}
