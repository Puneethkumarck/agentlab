package com.agentlab.coach.infrastructure.db;

import com.agentlab.coach.domain.session.Learner;

import lombok.RequiredArgsConstructor;

import org.jooq.DSLContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class LearnerLock {

  private final DSLContext database;

  @Transactional(propagation = Propagation.MANDATORY)
  public void hold(Learner learner) {
    database.fetch(
        "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", "coach:" + learner.name());
  }
}
