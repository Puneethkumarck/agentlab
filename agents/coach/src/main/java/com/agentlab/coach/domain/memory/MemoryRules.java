package com.agentlab.coach.domain.memory;

import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.text.Wording;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MemoryRules {

  private static final int MOST_PER_TURN = 5;
  private static final int LONGEST_STATEMENT = 200;

  public MemoryDecision decide(
      LearnerMessage message,
      CurrentMemories current,
      List<Proposal> proposals,
      MemoryGuard guard) {
    var ownWords = OwnWords.of(message.text());
    var remembered = new ArrayList<NewMemory>();
    var refused = new ArrayList<RefusedProposal>();
    for (var proposal : proposals) {
      var kind = proposal.kind();
      var quote = ownWords.sentencesAround(proposal.quote()).orElse(null);
      var replaced = current.labelled(proposal.replaces()).map(Memory::id).orElse(null);
      if (remembered.size() + refused.size() >= MOST_PER_TURN) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.TOO_MANY));
      } else if (!guard.passes(proposal.statement() + "\n" + proposal.quote())) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.GUARD));
      } else if (kind == null) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.UNKNOWN_KIND));
      } else if (!isShort(proposal.statement())) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.NOT_SHORT));
      } else if (quote == null) {
        refused.add(RefusedProposal.of(proposal, whereElse(message, proposal.quote())));
      } else if (!guard.passes(quote)) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.GUARD));
      } else if (proposal.replaces() != null && replaced == null) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.UNKNOWN_MEMORY));
      } else if (isKnown(proposal.statement(), current)) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.ALREADY_REMEMBERED));
      } else {
        remembered.add(
            new NewMemory(UUID.randomUUID(), kind, proposal.statement(), quote, replaced));
      }
    }
    return new MemoryDecision(remembered, refused);
  }

  private static boolean isShort(String statement) {
    return !statement.isEmpty() && statement.length() <= LONGEST_STATEMENT;
  }

  private static RefusalReason whereElse(LearnerMessage message, String quote) {
    if (Wording.contains(message.text(), quote)) {
      return RefusalReason.FROM_QUOTED_TEXT;
    }
    var material = message.material();
    return material != null && Wording.contains(material, quote)
        ? RefusalReason.FROM_MATERIAL
        : RefusalReason.NOT_IN_MESSAGE;
  }

  private static boolean isKnown(String statement, CurrentMemories current) {
    return current.all().stream().map(Memory::statement).anyMatch(statement::equalsIgnoreCase);
  }
}
