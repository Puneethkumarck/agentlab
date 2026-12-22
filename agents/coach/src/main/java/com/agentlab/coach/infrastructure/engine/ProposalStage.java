package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.MemoryRules;
import com.agentlab.coach.domain.memory.Proposal;
import com.agentlab.coach.domain.memory.RefusedProposal;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ProposalStage {

  private final MemoryRules rules;
  private final MemoryCheckStage check;
  private final Guardrails guardrails;
  private final AuditLog audit;

  MemoryDecision decide(
      RunContext run, LearnerMessage message, CurrentMemories current, List<Proposal> proposals) {
    var byCode =
        rules.decide(message, current, proposals, text -> guardrails.passesOutput(run, text));
    var decision = check.check(run, byCode);
    decision.refused().forEach(refused -> audit.record(event(run, refused)));
    return decision;
  }

  private static AuditEvent event(RunContext run, RefusedProposal refused) {
    var kind = refused.kind();
    return new AuditEvent.MemoryRefused(
        run.id().toString(), kind == null ? null : kind.name(), refused.reason().name());
  }
}
