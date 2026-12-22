package com.agentlab.coach.application.session;

import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.domain.turn.TurnRun;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TurnRecorder {

  private final StudySessionRepository sessions;
  private final MemoryRepository memories;
  private final Clock clock;

  @Transactional
  public void record(HeldSession held, LearnerMessage message, TurnRun.Replied replied) {
    var turn =
        Turn.builder()
            .number(held.session().nextTurnNumber())
            .runId(held.runId())
            .at(clock.instant().truncatedTo(ChronoUnit.MICROS))
            .message(message)
            .reply(replied.reply())
            .build();
    sessions.store(held, replied.summary(), turn);
    memories.add(held.session(), turn, replied.memories().remembered());
  }
}
