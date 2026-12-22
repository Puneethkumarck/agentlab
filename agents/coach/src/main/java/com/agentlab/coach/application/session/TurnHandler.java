package com.agentlab.coach.application.session;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.turn.Remembered;
import com.agentlab.coach.domain.turn.TurnEngine;
import com.agentlab.coach.domain.turn.TurnRun;

import lombok.RequiredArgsConstructor;

import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TurnHandler {

  private final StudySessionRepository sessions;
  private final MemoryRepository memories;
  private final EpisodeRepository episodes;
  private final TurnEngine engine;
  private final TurnRecorder recorder;
  private final TurnProperties properties;

  public TurnRun send(Learner learner, UUID session, LearnerMessage message) {
    var held =
        sessions
            .hold(learner, session, properties.lease())
            .orElseThrow(() -> SessionNotFoundException.of(session));
    try {
      var run = engine.reply(held, remembered(held.session()), message);
      if (run instanceof TurnRun.Replied replied) {
        recorder.record(held, message, replied);
      }
      return run;
    } finally {
      sessions.release(held);
    }
  }

  private Remembered remembered(StudySession session) {
    var learner = session.learner();
    return new Remembered(
        new CurrentMemories(memories.all(learner)),
        session.hasTurnsOfItsOwn() ? null : episodes.newest(learner).orElse(null));
  }
}
