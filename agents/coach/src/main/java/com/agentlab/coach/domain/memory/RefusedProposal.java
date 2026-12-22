package com.agentlab.coach.domain.memory;

import java.util.EnumSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public record RefusedProposal(
    @Nullable MemoryKind kind, @Nullable String statement, RefusalReason reason) {

  private static final Set<RefusalReason> WITHOUT_ITS_TEXT =
      EnumSet.of(RefusalReason.GUARD, RefusalReason.TOO_MANY);

  static RefusedProposal of(Proposal proposal, RefusalReason reason) {
    var statement = WITHOUT_ITS_TEXT.contains(reason) ? null : proposal.statement();
    return new RefusedProposal(proposal.kind(), statement, reason);
  }
}
