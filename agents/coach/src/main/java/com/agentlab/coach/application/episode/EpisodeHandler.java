package com.agentlab.coach.application.episode;

import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.episode.EpisodeRun;
import com.agentlab.coach.domain.episode.EpisodeWriter;
import com.agentlab.coach.domain.episode.TextEmbedder;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.core.NestedRuntimeException;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EpisodeHandler {

  private final StudySessionRepository sessions;
  private final EpisodeWriter writer;
  private final EpisodeRepository episodes;
  private final TextEmbedder embedder;
  private final Course course;

  public void writeMissing(Learner learner) {
    sessions.takeWithoutEpisode(learner).forEach(this::write);
  }

  public void writeUntried(Learner learner) {
    sessions.takeWithUntriedEpisode(learner).forEach(this::write);
  }

  private void write(StudySession session) {
    try {
      switch (writer.write(session)) {
        case EpisodeRun.Written written -> store(session, written);
        case EpisodeRun.Stopped stopped ->
            log.warn(
                "Run {} wrote no episode of the session {}: {}",
                stopped.runId(),
                session.id(),
                stopped.outcome());
      }
    } catch (ModelUnavailableException | ModelServerException | NestedRuntimeException failure) {
      log.warn("The session {} has no episode", session.id(), failure);
    }
  }

  private void store(StudySession session, EpisodeRun.Written written) {
    var text = written.episode().recallText(course);
    if (!episodes.add(session.learner(), written.episode(), text, embedder.embedText(text))) {
      log.info(
          "The episode of run {} was not stored: the session {} has one already or was deleted",
          written.runId(),
          session.id());
    }
  }
}
