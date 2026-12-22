package com.agentlab.regulation.domain.corpus;

import java.util.List;

public record ActStructure(
    List<Division> divisions, List<Reference> references, List<DefinedTerm> terms) {

  public ActStructure {
    divisions = List.copyOf(divisions);
    references = List.copyOf(references);
    terms = List.copyOf(terms);
  }

  public static ActStructure none() {
    return new ActStructure(List.of(), List.of(), List.of());
  }
}
