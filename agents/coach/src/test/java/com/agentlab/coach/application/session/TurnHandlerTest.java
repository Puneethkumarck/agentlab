package com.agentlab.coach.application.session;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.memories;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.exceptions.TurnNotStoredException;
import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.memory.MemoryDecision;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.session.HeldSession;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.turn.Remembered;
import com.agentlab.coach.domain.turn.TurnEngine;
import com.agentlab.coach.domain.turn.TurnRun;
import com.agentlab.platform.run.RunOutcome;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TurnHandlerTest {

  private static final LearnerMessage MESSAGE = new LearnerMessage("Message 2", null);
  private static final CurrentMemories CURRENT = memories(2);
  private static final TurnProperties PROPERTIES =
      new TurnProperties(
          new TurnProperties.Prompt("v1", "v1", "v1", "v1"),
          new TurnProperties.Run(8, 60_000, Duration.ofMinutes(2)),
          new TurnProperties.Compaction(12_000, 4),
          Duration.ofMinutes(1));

  private final StudySession session =
      emptySession().toBuilder().turns(List.of(turn(1, "wind"))).build();
  private final HeldSession held = new HeldSession(session, turn(2).runId(), 1);

  @Mock private StudySessionRepository sessions;
  @Mock private MemoryRepository memories;
  @Mock private EpisodeRepository episodes;
  @Mock private TurnEngine engine;
  @Mock private TurnRecorder recorder;
  private TurnHandler handler;

  @BeforeEach
  void handlerOfTheSession() {
    handler = new TurnHandler(sessions, memories, episodes, engine, recorder, PROPERTIES);
  }

  @Test
  void shouldStoreTheNextTurnAndReleaseTheSession() {
    // given
    var summary = new Summary("Ada reads the wind.", 1);
    var run =
        new TurnRun.Replied(held.runId(), summary, turn(2, "wind").reply(), MemoryDecision.NOTHING);
    given(sessions.hold(ADA, session.id(), Duration.ofMinutes(3))).willReturn(Optional.of(held));
    given(memories.all(ADA)).willReturn(CURRENT.all());
    given(engine.reply(held, new Remembered(CURRENT, null), MESSAGE)).willReturn(run);

    // when
    var ended = handler.send(ADA, session.id(), MESSAGE);

    // then
    assertThat(ended).isEqualTo(run);
    then(recorder).should().record(held, MESSAGE, run);
    then(sessions).should().release(held);
  }

  @Test
  void shouldStoreNothingOfAStoppedRunAndReleaseTheSession() {
    // given
    var run = new TurnRun.Stopped(held.runId(), RunOutcome.TIMEOUT);
    given(sessions.hold(ADA, session.id(), Duration.ofMinutes(3))).willReturn(Optional.of(held));
    given(memories.all(ADA)).willReturn(CURRENT.all());
    given(engine.reply(held, new Remembered(CURRENT, null), MESSAGE)).willReturn(run);

    // when
    var ended = handler.send(ADA, session.id(), MESSAGE);

    // then
    assertThat(ended).isEqualTo(run);
    then(sessions).should().release(held);
    then(recorder).shouldHaveNoInteractions();
  }

  @Test
  void shouldFailInsteadOfGivingAReplyThatWasNotStored() {
    // given
    var run = new TurnRun.Replied(held.runId(), null, turn(2).reply(), MemoryDecision.NOTHING);
    var notStored = TurnNotStoredException.holdLost(held);
    given(sessions.hold(ADA, session.id(), Duration.ofMinutes(3))).willReturn(Optional.of(held));
    given(memories.all(ADA)).willReturn(CURRENT.all());
    given(engine.reply(held, new Remembered(CURRENT, null), MESSAGE)).willReturn(run);
    willThrow(notStored).given(recorder).record(held, MESSAGE, run);

    // when
    var thrown = catchThrowable(() -> handler.send(ADA, session.id(), MESSAGE));

    // then
    assertThat(thrown).isEqualTo(notStored);
    then(sessions).should().release(held);
  }

  @Test
  void shouldNotCallTheModelWithoutTheSession() {
    // given
    var busy = TurnInProgressException.of(session.id());
    given(sessions.hold(ADA, session.id(), Duration.ofMinutes(3))).willThrow(busy);

    // when
    var thrown = catchThrowable(() -> handler.send(ADA, session.id(), MESSAGE));

    // then
    assertThat(thrown).isEqualTo(busy);
    then(engine).shouldHaveNoInteractions();
  }

  @Test
  void shouldShowTheNewestEpisodeInTheFirstTurnOfASession() {
    // given
    var first = new HeldSession(emptySession(), turn(1).runId(), 0);
    var episode = episode(new UUID(0, 9), MONDAY);
    var run = new TurnRun.Stopped(first.runId(), RunOutcome.TIMEOUT);
    given(sessions.hold(ADA, session.id(), Duration.ofMinutes(3))).willReturn(Optional.of(first));
    given(memories.all(ADA)).willReturn(CURRENT.all());
    given(episodes.newest(ADA)).willReturn(Optional.of(episode));
    given(engine.reply(first, new Remembered(CURRENT, episode), MESSAGE)).willReturn(run);

    // when
    var ended = handler.send(ADA, session.id(), MESSAGE);

    // then
    assertThat(ended).isEqualTo(run);
  }
}
