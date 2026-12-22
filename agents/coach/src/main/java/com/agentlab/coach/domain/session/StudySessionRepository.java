package com.agentlab.coach.domain.session;

import com.agentlab.platform.run.RunId;

import java.time.Duration;
import java.util.UUID;

public interface StudySessionRepository {

  StudySession open(Learner learner);

  StudySession read(Learner learner, UUID id);

  StudySession close(Learner learner, UUID id);

  HeldSession hold(Learner learner, UUID id, RunId runId, Duration lease);

  void store(HeldSession held, Turn turn);

  void release(HeldSession held);
}
