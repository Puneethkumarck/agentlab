package com.agentlab.regulation.application.question;

import com.agentlab.regulation.domain.answer.AnswerEngine;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.answer.SavedRun;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.answer.SavedRunRepository;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.domain.exceptions.SavedRunRefusedException;
import com.agentlab.regulation.domain.exceptions.SavedRunTakenException;
import com.agentlab.regulation.domain.search.ProvisionLookup;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class QuestionHandler {

  private final ProvisionLookup lookup;
  private final AnswerEngine engine;
  private final SavedRunRepository savedRuns;
  private final ApplicationAvailability availability;

  public AnswerRun ask(Question question, @Nullable SavedRunId savedRunId) {
    if (savedRunId != null && !engine.savesRuns()) {
      throw SavedRunRefusedException.variantSavesNoRuns();
    }
    if (availability.getReadinessState() == ReadinessState.REFUSING_TRAFFIC) {
      throw LawsNotLoadedException.of();
    }
    if (savedRunId == null) {
      return start(question, null);
    }
    return savedRuns
        .find(savedRunId)
        .map(saved -> askAgain(question, saved))
        .orElseGet(() -> start(question, savedRunId));
  }

  private AnswerRun askAgain(Question question, SavedRun saved) {
    if (saved.origin() != null) {
      throw SavedRunTakenException.byABranch();
    }
    if (!saved.asks(question)) {
      throw SavedRunTakenException.of();
    }
    if (saved.outcome() != null) {
      return saved.outcome();
    }
    if (saved.isGoing()) {
      throw RunStillGoingException.of();
    }
    return saved.versions().equals(engine.versions())
        ? engine.goOn(question, saved.id())
        : start(question, saved.id());
  }

  private AnswerRun start(Question question, @Nullable SavedRunId savedRunId) {
    lookup.refuseUnknownActs(question.acts());
    return engine.answer(question, savedRunId);
  }
}
