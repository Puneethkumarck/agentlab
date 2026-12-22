package com.agentlab.coach.domain.memory;

import com.agentlab.coach.domain.session.LearnerMessage;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@RequiredArgsConstructor
public class MemoryRules {

  private static final int MOST_PER_TURN = 5;
  private static final int LONGEST_STATEMENT = 200;

  private final MemoryGuard guard;

  public MemoryDecision decide(
      LearnerMessage message, CurrentMemories current, List<Proposal> proposals) {
    var ownWords = OwnWords.of(message.text());
    var remembered = new ArrayList<NewMemory>();
    var refused = new ArrayList<RefusedProposal>();
    for (var proposal : proposals) {
      var kind = proposal.kind();
      var quote = ownWords.sentencesAround(proposal.quote()).orElse(null);
      var replaced = current.labelled(proposal.replaces()).map(Memory::id).orElse(null);
      if (!guard.passes(proposal.statement() + "\n" + proposal.quote())) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.GUARD));
      } else if (remembered.size() + refused.size() >= MOST_PER_TURN) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.TOO_MANY));
      } else if (kind == null) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.UNKNOWN_KIND));
      } else if (!isShort(proposal.statement())) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.NOT_SHORT));
      } else if (quote == null) {
        refused.add(RefusedProposal.of(proposal, whereElse(message, proposal.quote())));
      } else if (!guard.passes(quote)) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.GUARD));
      } else if (proposal.replaces() != null && isUnknown(replaced, remembered)) {
        refused.add(RefusedProposal.of(proposal, RefusalReason.UNKNOWN_MEMORY));
      } else if (isKnown(proposal.statement(), current, remembered)) {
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
    if (OwnWords.contains(message.text(), quote)) {
      return RefusalReason.FROM_QUOTED_TEXT;
    }
    var material = message.material();
    return material != null && OwnWords.contains(material, quote)
        ? RefusalReason.FROM_MATERIAL
        : RefusalReason.NOT_IN_MESSAGE;
  }

  private static boolean isUnknown(@Nullable UUID replaced, List<NewMemory> remembered) {
    return replaced == null
        || remembered.stream().anyMatch(memory -> replaced.equals(memory.replaces()));
  }

  private static boolean isKnown(
      String statement, CurrentMemories current, List<NewMemory> remembered) {
    return current.all().stream().map(Memory::statement).anyMatch(statement::equalsIgnoreCase)
        || remembered.stream().map(NewMemory::statement).anyMatch(statement::equalsIgnoreCase);
  }
}
