package com.agentlab.coach.infrastructure.db.episode;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;
import static com.agentlab.coach.test.fixtures.SessionFixtures.storeNext;
import static com.agentlab.coach.test.fixtures.SessionFixtures.turn;

import com.agentlab.coach.CoachIntegrationTest;
import com.agentlab.coach.domain.episode.Embedding;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.test.config.MovableClockConfiguration;
import com.agentlab.platform.test.clock.MovableClock;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import(MovableClockConfiguration.class)
abstract class EpisodeIntegrationTest extends CoachIntegrationTest {

  @Autowired protected EpisodeRepository episodes;
  @Autowired protected StudySessionRepository sessions;
  @Autowired private MovableClock clock;

  @BeforeEach
  void backToMonday() {
    clock.reset();
  }

  protected Episode add(Learner owner, String text, Embedding embedding) {
    var session = closedSession(owner);
    var episode = episode(session.id(), session.closedAt()).toBuilder().hard(text).build();
    episodes.add(owner, episode, text, embedding);
    return episode;
  }

  protected StudySession closedSession(Learner owner) {
    clock.advance(Duration.ofHours(1));
    var session = sessions.open(owner);
    storeNext(sessions, session, null, turn(1));
    return sessions.close(owner, session.id()).orElseThrow();
  }
}
