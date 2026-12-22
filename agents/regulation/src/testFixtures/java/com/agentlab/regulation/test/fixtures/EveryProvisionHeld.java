package com.agentlab.regulation.test.fixtures;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.heldProvision;

import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.SearchableAct;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public final class EveryProvisionHeld implements CorpusRepository {

  private final List<HeldAct> acts;

  public EveryProvisionHeld(String... acts) {
    this.acts = Arrays.stream(acts).map(act -> new HeldAct(ActFixtures.details(act), 1)).toList();
  }

  @Override
  public String hash() {
    return "every-provision";
  }

  @Override
  public boolean replaceUnlessStored(String hash, Supplier<List<SearchableAct>> searchable) {
    return false;
  }

  @Override
  public List<HeldAct> heldActs() {
    return acts;
  }

  @Override
  public List<HeldProvision> withAllBelow(ProvisionAddress address) {
    return List.of(heldProvision(address.toString(), "Text of " + address));
  }

  @Override
  public List<HeldProvision> above(ProvisionAddress address) {
    return List.of();
  }
}
