package com.agentlab.regulation.domain.corpus;

import com.agentlab.regulation.domain.search.SearchableAct;

import java.util.List;
import java.util.function.Supplier;

public interface CorpusRepository {

  boolean replaceUnlessStored(String hash, Supplier<List<SearchableAct>> acts);

  String hash();

  List<HeldAct> heldActs();

  List<HeldProvision> withAllBelow(ProvisionAddress address);

  List<HeldProvision> above(ProvisionAddress address);
}
