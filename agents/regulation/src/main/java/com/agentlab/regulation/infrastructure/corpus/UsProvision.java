package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.stream.Stream;

record UsProvision(
    Provision provision, List<Link> links, List<String> definedTerms, boolean amendsAnotherLaw) {

  UsProvision {
    links = List.copyOf(links);
    definedTerms = List.copyOf(definedTerms);
  }

  ProvisionAddress address() {
    return provision.address();
  }

  Stream<DefinedTerm> terms() {
    return definedTerms.stream().distinct().map(term -> new DefinedTerm(term, address()));
  }

  record Link(int start, int end) {}
}
