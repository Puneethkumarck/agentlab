package com.agentlab.coach.application.episode;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.GUSTS;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.TREES;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;
import static com.agentlab.coach.test.fixtures.EpisodeFixtures.pointingAt;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static com.agentlab.coach.test.fixtures.SessionFixtures.sessionOfTurns;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.episode.EpisodeRun;
import com.agentlab.coach.domain.episode.EpisodeWriter;
import com.agentlab.coach.domain.episode.TextEmbedder;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class EpisodeHandlerTest {

  private static final StudySession FIRST =
      sessionOfTurns(2).toBuilder().closedAt(MONDAY.plusSeconds(600)).build();
  private static final StudySession SECOND =
      FIRST.toBuilder().id(new UUID(0, 2)).closedAt(MONDAY.plusSeconds(1200)).build();
  private static final RunId RUN = new RunId(new UUID(3, 1));
  private static final String TEXT = "Reading the wind. " + GUSTS + " " + TREES;

  @Mock private StudySessionRepository sessions;
  @Mock private EpisodeWriter writer;
  @Mock private EpisodeRepository episodes;
  @Mock private TextEmbedder embedder;
  private EpisodeHandler handler;

  @BeforeEach
  void handlerOfTheCourse() {
    handler = new EpisodeHandler(sessions, writer, episodes, embedder, kiteCourse());
  }

  @Test
  void shouldStoreTheEpisodeOfEverySessionThatOwesOne() {
    // given
    var second = episode(SECOND.id(), MONDAY.plusSeconds(1200));
    var first = episode(FIRST.id(), MONDAY.plusSeconds(600));
    given(sessions.takeWithoutEpisode(ADA)).willReturn(List.of(SECOND, FIRST));
    given(writer.write(SECOND)).willReturn(new EpisodeRun.Written(RUN, second));
    given(writer.write(FIRST)).willReturn(new EpisodeRun.Written(RUN, first));
    given(embedder.embedText(TEXT)).willReturn(pointingAt(1));

    // when
    handler.writeMissing(ADA);

    // then
    then(episodes).should().add(ADA, second, TEXT, pointingAt(1));
    then(episodes).should().add(ADA, first, TEXT, pointingAt(1));
  }

  static Stream<RuntimeException> failures() {
    var cause = new IllegalStateException("down");
    return Stream.of(
        ModelUnavailableException.forRun(RUN, cause), ModelServerException.forRun(RUN, cause));
  }

  @ParameterizedTest
  @MethodSource("failures")
  void shouldGoOnWithTheNextSessionWhenNoModelAnswers(RuntimeException failure) {
    // given
    var first = episode(FIRST.id(), MONDAY.plusSeconds(600));
    given(sessions.takeWithoutEpisode(ADA)).willReturn(List.of(SECOND, FIRST));
    given(writer.write(SECOND)).willThrow(failure);
    given(writer.write(FIRST)).willReturn(new EpisodeRun.Written(RUN, first));
    given(embedder.embedText(TEXT)).willReturn(pointingAt(1));

    // when
    handler.writeMissing(ADA);

    // then
    then(episodes).should().add(ADA, first, TEXT, pointingAt(1));
    then(episodes).shouldHaveNoMoreInteractions();
  }

  @Test
  void shouldStoreNothingOfARunThatStopped() {
    // given
    given(sessions.takeWithoutEpisode(ADA)).willReturn(List.of(FIRST));
    given(writer.write(FIRST)).willReturn(new EpisodeRun.Stopped(RUN, RunOutcome.TIMEOUT));

    // when
    handler.writeMissing(ADA);

    // then
    then(episodes).shouldHaveNoInteractions();
  }

  @Test
  void shouldGoOnWithTheNextSessionWhenAnEpisodeCannotBeStored() {
    // given
    var second = episode(SECOND.id(), MONDAY.plusSeconds(1200));
    var first = episode(FIRST.id(), MONDAY.plusSeconds(600));
    given(sessions.takeWithoutEpisode(ADA)).willReturn(List.of(SECOND, FIRST));
    given(writer.write(SECOND)).willReturn(new EpisodeRun.Written(RUN, second));
    given(writer.write(FIRST)).willReturn(new EpisodeRun.Written(RUN, first));
    given(embedder.embedText(TEXT)).willReturn(pointingAt(1));
    given(episodes.add(ADA, second, TEXT, pointingAt(1)))
        .willThrow(new DataIntegrityViolationException("refused"));

    // when
    handler.writeMissing(ADA);

    // then
    then(episodes).should().add(ADA, first, TEXT, pointingAt(1));
  }

  @Test
  void shouldWriteOnlyUntriedEpisodesWhenAskedForThose() {
    // given
    var first = episode(FIRST.id(), MONDAY.plusSeconds(600));
    given(sessions.takeWithUntriedEpisode(ADA)).willReturn(List.of(FIRST));
    given(writer.write(FIRST)).willReturn(new EpisodeRun.Written(RUN, first));
    given(embedder.embedText(TEXT)).willReturn(pointingAt(1));

    // when
    handler.writeUntried(ADA);

    // then
    then(episodes).should().add(ADA, first, TEXT, pointingAt(1));
  }
}
