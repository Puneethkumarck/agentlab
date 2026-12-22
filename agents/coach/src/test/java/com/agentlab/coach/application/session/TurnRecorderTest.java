package com.agentlab.coach.application.session;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.newFact;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.sessionOfTurns;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.mockito.BDDMockito.then;

import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.turn.TurnRun;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TurnRecorderTest {

  @Mock private StudySessionRepository sessions;
  @Mock private MemoryRepository memories;

  @Test
  void shouldStoreTheTurnWithItsMemories() {
    // given
    var clock = Clock.fixed(MONDAY.plusSeconds(120), ZoneOffset.UTC);
    var recorder = new TurnRecorder(sessions, memories, clock);
    var second = turn(2, "wind");
    var held = new HeldSession(sessionOfTurns(1), second.runId(), 1);
    var summary = new Summary("Ada reads the wind.", 1);
    var remembered = List.of(newFact("Is a nurse", "I am a nurse.", null));
    var decision = new MemoryDecision(remembered, List.of());
    var replied = new TurnRun.Replied(held.runId(), summary, second.reply(), decision);

    // when
    recorder.record(held, second.message(), replied);

    // then
    then(sessions).should().store(held, summary, second);
    then(memories).should().add(held.session(), second, remembered);
  }
}
