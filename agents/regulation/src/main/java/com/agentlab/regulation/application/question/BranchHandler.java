package com.agentlab.regulation.application.question;

import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Branch;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.BranchRefusedException;
import com.agentlab.regulation.domain.exceptions.SavedRunRefusedException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BranchHandler {

  private final AnswerEngine engine;
  private final SavedRunRepository savedRuns;

  public AnswerRun branch(Branch branch) {
    if (!engine.savesRuns()) {
      throw SavedRunRefusedException.variantSavesNoRuns();
    }
    var id = branch.from().run();
    var original = savedRuns.find(id).orElseThrow(() -> BranchRefusedException.unknown(id));
    if (original.isGoing()) {
      throw BranchRefusedException.stillGoing(id);
    }
    var question = original.question();
    if (question == null) {
      throw BranchRefusedException.withoutQuestion(id);
    }
    if (!original.versions().equals(engine.versions())) {
      throw BranchRefusedException.otherVersions(id);
    }
    return engine.branch(question, branch);
  }
}
