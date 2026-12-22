package com.agentlab.coach.application.session;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.domain.turn.TurnEngine;
import com.agentlab.coach.domain.turn.TurnRun;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TurnHandler {

  private final StudySessionRepository sessions;
  private final TurnEngine engine;
  private final TurnProperties properties;
  private final Clock clock;

  public TurnRun send(Learner learner, UUID session, LearnerMessage message) {
    var held =
        sessions
            .hold(learner, session, properties.lease())
            .orElseThrow(() -> SessionNotFoundException.of(session));
    try {
      var run = engine.reply(held, message);
      if (run instanceof TurnRun.Replied replied) {
        sessions.store(held, replied.summary(), turn(held, message, replied.reply()));
      }
      return run;
    } finally {
      sessions.release(held);
    }
  }

  private Turn turn(HeldSession held, LearnerMessage message, CoachReply reply) {
    return Turn.builder()
        .number(held.session().nextTurnNumber())
        .runId(held.runId())
        .at(clock.instant().truncatedTo(ChronoUnit.MICROS))
        .message(message)
        .reply(reply)
        .build();
  }
}
