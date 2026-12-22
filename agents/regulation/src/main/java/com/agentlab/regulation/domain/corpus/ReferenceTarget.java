package com.agentlab.regulation.domain.corpus;

public sealed interface ReferenceTarget {

  record ToProvision(ProvisionAddress address) implements ReferenceTarget {}

  record ToDivision(String act, String name) implements ReferenceTarget {}

  record ToOutsideAct(String act, String place) implements ReferenceTarget {}

  record ToAnnex(String annex) implements ReferenceTarget {}

  record NotUnderstood() implements ReferenceTarget {}
}
