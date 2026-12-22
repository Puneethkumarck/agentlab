package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

class HeldPlaces {

  private final Map<ActNumber, String> actsByNumber;
  private final Map<String, List<Division>> divisions;
  private final Set<ProvisionAddress> addresses;
  private final Set<ProvisionAddress> paragraphs;
  private final Map<ProvisionAddress, List<ProvisionAddress>> below;
  private final Map<String, List<ProvisionAddress>> articles;

  HeldPlaces(List<Act> acts) {
    actsByNumber =
        acts.stream()
            .filter(act -> ActNumber.ofIdentifier(act.details().identifier()).isPresent())
            .collect(
                toMap(
                    act -> ActNumber.ofIdentifier(act.details().identifier()).orElseThrow(),
                    act -> act.details().key()));
    divisions =
        acts.stream()
            .collect(toMap(act -> act.details().key(), act -> act.structure().divisions()));
    var all =
        acts.stream().flatMap(act -> act.provisions().stream()).map(Provision::address).toList();
    addresses = all.stream().collect(toSet());
    paragraphs =
        acts.stream()
            .flatMap(act -> act.provisions().stream())
            .filter(provision -> provision.kind() == ProvisionKind.PARAGRAPH)
            .map(Provision::address)
            .collect(toSet());
    below =
        all.stream()
            .filter(address -> address.parent().isPresent())
            .collect(groupingBy(address -> address.parent().orElseThrow()));
    articles =
        all.stream()
            .filter(address -> address.parent().isEmpty())
            .collect(groupingBy(ProvisionAddress::act));
  }

  Optional<String> actNumbered(ActNumber number) {
    return Optional.ofNullable(actsByNumber.get(number));
  }

  boolean holds(ProvisionAddress address) {
    return addresses.contains(address);
  }

  boolean isParagraph(ProvisionAddress address) {
    return paragraphs.contains(address);
  }

  List<ProvisionAddress> between(ProvisionAddress first, ProvisionAddress last) {
    if (!first.parent().equals(last.parent())) {
      return List.of();
    }
    var siblings =
        first
            .parent()
            .map(parent -> below.getOrDefault(parent, List.of()))
            .orElseGet(() -> articles.getOrDefault(first.act(), List.of()));
    var from = siblings.indexOf(first);
    var to = siblings.indexOf(last);
    return from < 0 || to < from ? List.of() : siblings.subList(from, to + 1);
  }

  List<String> divisionsOf(String act) {
    return divisions.getOrDefault(act, List.of()).stream().map(Division::name).toList();
  }

  Optional<String> titleOf(ProvisionAddress address) {
    return divisionsAround(address).stream().filter(name -> !name.contains(",")).findFirst();
  }

  Optional<String> chapterOf(ProvisionAddress address) {
    return divisionsAround(address).stream().filter(name -> name.contains(",")).findFirst();
  }

  private List<String> divisionsAround(ProvisionAddress address) {
    return divisions.getOrDefault(address.act(), List.of()).stream()
        .filter(division -> division.articles().contains(address.article()))
        .map(Division::name)
        .toList();
  }
}
