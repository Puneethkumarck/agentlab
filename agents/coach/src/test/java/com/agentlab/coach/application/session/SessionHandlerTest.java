package com.agentlab.coach.application.session;

import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.emptySession;
import static com.agentlab.coach.test.fixtures.SessionFixtures.sessionOfTurns;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.coach.application.episode.EpisodeHandler;
import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.session.StudySessionRepository;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SessionHandlerTest {

  private static final UUID ID = new UUID(0, 1);

  @Mock private StudySessionRepository sessions;
  @Mock private EpisodeHandler episodes;
  @InjectMocks private SessionHandler handler;

  @Test
  void shouldWriteMissingEpisodesWhenASessionOpens() {
    // given
    given(sessions.open(ADA)).willReturn(emptySession());

    // when
    handler.open(ADA);

    // then
    then(episodes).should().writeMissing(ADA);
  }

  @Test
  void shouldWriteOnlyAnUntriedEpisodeWhenASessionCloses() {
    // given
    given(sessions.close(ADA, ID)).willReturn(Optional.of(sessionOfTurns(1)));

    // when
    handler.close(ADA, ID);

    // then
    then(episodes).should().writeUntried(ADA);
    then(episodes).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldWriteMissingEpisodesWhenASessionIsForked() {
    // given
    given(sessions.fork(ADA, ID, 1)).willReturn(Optional.of(sessionOfTurns(1)));

    // when
    handler.fork(ADA, ID, 1);

    // then
    then(episodes).should().writeMissing(ADA);
  }

  @Test
  void shouldGiveTheFork() {
    // given
    var fork = sessionOfTurns(1);
    given(sessions.fork(ADA, ID, 1)).willReturn(Optional.of(fork));

    // when
    var given = handler.fork(ADA, ID, 1);

    // then
    assertThat(given).isEqualTo(fork);
  }

  @Test
  void shouldSayThatThereIsNoSessionToFork() {
    // given
    given(sessions.fork(ADA, ID, 1)).willReturn(Optional.empty());

    // when
    var thrown = catchThrowable(() -> handler.fork(ADA, ID, 1));

    // then
    assertThat(thrown).isInstanceOf(SessionNotFoundException.class);
    then(episodes).shouldHaveNoInteractions();
  }
}
