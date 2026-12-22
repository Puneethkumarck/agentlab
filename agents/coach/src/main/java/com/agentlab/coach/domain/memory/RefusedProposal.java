package com.agentlab.coach.domain.memory;

import org.jspecify.annotations.Nullable;

public record RefusedProposal(
    @Nullable MemoryKind kind, @Nullable String statement, RefusalReason reason) {

  static RefusedProposal of(Proposal proposal, RefusalReason reason) {
    return new RefusedProposal(
        proposal.kind(), reason == RefusalReason.GUARD ? null : proposal.statement(), reason);
  }
}
