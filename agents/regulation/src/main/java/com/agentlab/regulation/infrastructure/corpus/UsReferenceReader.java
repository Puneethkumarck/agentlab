package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.toMap;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

class UsReferenceReader {

  private final String shortName;
  private final List<UsProvision> provisions;
  private final UsPlaces places;
  private final Map<ProvisionAddress, String> ownTexts;

  UsReferenceReader(String shortName, List<UsProvision> provisions) {
    this.shortName = shortName;
    this.provisions = provisions;
    this.places = new UsPlaces(provisions.stream().map(UsProvision::provision).toList());
    this.ownTexts =
        provisions.stream()
            .collect(toMap(UsProvision::address, provision -> provision.provision().ownText()));
  }

  List<Reference> read() {
    return provisions.stream()
        .flatMap(provision ->
            new UsOwnText(provision, textsAbove(provision), shortName, places)
                .references().stream())
        .toList();
  }

  private List<String> textsAbove(UsProvision provision) {
    return Stream.iterate(
            provision.address().parent(),
            Optional::isPresent,
            above -> above.flatMap(ProvisionAddress::parent))
        .flatMap(Optional::stream)
        .map(ownTexts::get)
        .toList();
  }
}
