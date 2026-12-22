package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.groupingBy;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.corpus.Reference;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

class ReferenceReader {

  private static final String AMENDMENT_FOLLOWS = ":";
  private static final String QUOTE_OPENS = "‘";

  private final HeldPlaces held;

  ReferenceReader(List<Act> acts) {
    held = new HeldPlaces(acts);
  }

  List<Reference> read(Act act) {
    var below =
        act.provisions().stream()
            .filter(provision -> provision.address().parent().isPresent())
            .collect(groupingBy(provision -> provision.address().parent().orElseThrow()));
    return act.provisions().stream()
        .filter(provision -> provision.kind() == ProvisionKind.ARTICLE)
        .flatMap(article -> readUnit(article, below))
        .toList();
  }

  private Stream<Reference> readUnit(
      Provision provision, Map<ProvisionAddress, List<Provision>> below) {
    var references = new ArrayList<Reference>();
    readInto(references, provision, below, new PlaceResolver(held));
    return references.stream();
  }

  private void readInto(
      List<Reference> references,
      Provision provision,
      Map<ProvisionAddress, List<Provision>> below,
      PlaceResolver resolver) {
    var opening = provision.opening().length();
    var quoted = readLines(references, provision, 0, opening, false, resolver);
    for (var child : below.getOrDefault(provision.address(), List.of())) {
      var own = child.kind() == ProvisionKind.PARAGRAPH ? new PlaceResolver(held) : resolver;
      readInto(references, child, below, own);
    }
    readLines(references, provision, opening, provision.ownText().length(), quoted, resolver);
  }

  private static boolean readLines(
      List<Reference> references,
      Provision provision,
      int from,
      int to,
      boolean quotedBefore,
      PlaceResolver resolver) {
    var quoted = quotedBefore;
    var lineBefore = "";
    var position = from;
    for (var line : provision.ownText().substring(from, to).split("\n", -1)) {
      quoted |= lineBefore.endsWith(AMENDMENT_FOLLOWS) && line.startsWith(QUOTE_OPENS);
      references.addAll(resolver.read(provision.address(), position, line, quoted));
      position += line.length() + 1;
      lineBefore = line;
    }
    return quoted;
  }
}
