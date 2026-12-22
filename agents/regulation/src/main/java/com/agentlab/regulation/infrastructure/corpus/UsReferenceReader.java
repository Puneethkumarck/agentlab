package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Reference;

import java.util.List;

class UsReferenceReader {

  private final String shortName;
  private final List<UsProvision> provisions;
  private final UsPlaces places;

  UsReferenceReader(String shortName, List<UsProvision> provisions) {
    this.shortName = shortName;
    this.provisions = provisions;
    this.places = new UsPlaces(provisions.stream().map(UsProvision::provision).toList());
  }

  List<Reference> read() {
    return provisions.stream()
        .flatMap(provision -> new UsOwnText(provision, shortName, places).references().stream())
        .toList();
  }
}
