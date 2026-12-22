package com.agentlab.regulation.domain.corpus;

import java.util.List;
import java.util.function.Supplier;

public interface CorpusRepository {

  boolean replaceUnlessStored(String hash, Supplier<List<Act>> acts);

  List<HeldAct> heldActs();
}
