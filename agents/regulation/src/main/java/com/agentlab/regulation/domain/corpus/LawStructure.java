package com.agentlab.regulation.domain.corpus;

import java.util.List;

public interface LawStructure {

  List<Reference> outOf(ProvisionAddress provision);

  List<Reference> into(ProvisionAddress provision);

  Division division(String act, String name);

  List<DefinedTerm> terms();
}
