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
import java.util.regex.Pattern;
import java.util.stream.Stream;

class ReferenceReader {

  private static final Pattern AMENDMENT_FOLLOWS =
      Pattern.compile("\\b(?:amended|replaced|inserted|added)\\b.*:$");
  private static final Pattern AMENDS_ANOTHER_LAW = Pattern.compile("Amendments? (?:to|of) .*");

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
    var amends = AMENDS_ANOTHER_LAW.matcher(provision.articleTitle()).matches();
    readInto(references, provision, below, amends, new PlaceResolver(held));
    return references.stream();
  }

  private void readInto(
      List<Reference> references,
      Provision provision,
      Map<ProvisionAddress, List<Provision>> below,
      boolean amends,
      PlaceResolver resolver) {
    var opening = provision.opening().length();
    var amending = readLines(references, provision, 0, opening, amends, resolver);
    for (var child : below.getOrDefault(provision.address(), List.of())) {
      var own = child.kind() == ProvisionKind.PARAGRAPH ? new PlaceResolver(held) : resolver;
      readInto(references, child, below, amending, own);
    }
    readLines(references, provision, opening, provision.ownText().length(), amending, resolver);
  }

  private static boolean readLines(
      List<Reference> references,
      Provision provision,
      int from,
      int to,
      boolean amendsBefore,
      PlaceResolver resolver) {
    var amends = amendsBefore;
    var position = from;
    for (var line : provision.ownText().substring(from, to).split("\n", -1)) {
      references.addAll(resolver.read(provision.address(), position, line, amends));
      amends |= AMENDMENT_FOLLOWS.matcher(line).find();
      position += line.length() + 1;
    }
    return amends;
  }
}
