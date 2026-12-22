package com.agentlab.regulation.domain.answer;

import com.agentlab.platform.run.RunId;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.Optional;

public record CitableActs(List<ActDetails> acts) {

  public CitableActs {
    acts = List.copyOf(acts);
  }

  public String pinpoint(ProvisionAddress address) {
    return address.pinpointIn(
        acts.stream()
            .filter(act -> act.key().equals(address.act()))
            .map(ActDetails::shortName)
            .findFirst()
            .orElseThrow());
  }

  public AnswerRun answered(RunId runId, FinalAnswer answer, GivenProvisions given, int step) {
    var claims =
        answer.claims().stream()
            .map(claim -> new CitedClaim(claim.text().strip(), citations(claim, given, step)))
            .toList();
    var cited =
        claims.stream()
            .flatMap(claim -> claim.citations().stream())
            .map(citation -> citation.address().act())
            .toList();
    return new AnswerRun.Answered(
        runId, claims, acts.stream().filter(act -> cited.contains(act.key())).toList());
  }

  private List<Citation> citations(Claim claim, GivenProvisions given, int step) {
    return claim.citations().stream()
        .map(ProvisionAddress::read)
        .flatMap(Optional::stream)
        .distinct()
        .map(address -> given.inFullBefore(step, address))
        .flatMap(Optional::stream)
        .map(this::citation)
        .toList();
  }

  private Citation citation(HeldProvision provision) {
    return new Citation(provision.address(), pinpoint(provision.address()), provision.text());
  }
}
