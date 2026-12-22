package com.agentlab.regulation.domain.corpus;

import java.util.List;
import java.util.Optional;

public interface LawStructure {

  List<Reference> outOf(ProvisionAddress provision);

  List<Reference> into(ProvisionAddress provision);

  Optional<Division> division(String act, String name);

  List<DefinedTerm> terms();
}
