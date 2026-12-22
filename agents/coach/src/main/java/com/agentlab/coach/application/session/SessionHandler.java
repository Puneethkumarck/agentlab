package com.agentlab.coach.application.session;

import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;

import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionHandler {

  private final StudySessionRepository sessions;

  public StudySession open(Learner learner) {
    return sessions.open(learner);
  }

  public StudySession read(Learner learner, UUID id) {
    return sessions.read(learner, id).orElseThrow(() -> SessionNotFoundException.of(id));
  }

  public StudySession fork(Learner learner, UUID id, int afterTurn) {
    return sessions.fork(learner, id, afterTurn).orElseThrow(() -> SessionNotFoundException.of(id));
  }

  public StudySession close(Learner learner, UUID id) {
    return sessions.close(learner, id).orElseThrow(() -> SessionNotFoundException.of(id));
  }
}
