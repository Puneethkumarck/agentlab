package com.agentlab.coach.application.session;

import com.agentlab.coach.application.episode.EpisodeHandler;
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
  private final EpisodeHandler episodes;

  public StudySession open(Learner learner) {
    var opened = sessions.open(learner);
    episodes.writeMissing(learner);
    return opened;
  }

  public StudySession read(Learner learner, UUID id) {
    return sessions.read(learner, id).orElseThrow(() -> SessionNotFoundException.of(id));
  }

  public StudySession fork(Learner learner, UUID id, int afterTurn) {
    var fork =
        sessions.fork(learner, id, afterTurn).orElseThrow(() -> SessionNotFoundException.of(id));
    episodes.writeMissing(learner);
    return fork;
  }

  public StudySession close(Learner learner, UUID id) {
    var closed = sessions.close(learner, id).orElseThrow(() -> SessionNotFoundException.of(id));
    episodes.writeUntried(learner);
    return closed;
  }
}
