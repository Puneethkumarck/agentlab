package com.agentlab.coach.domain.episode;

import com.agentlab.coach.domain.session.StudySession;

public interface EpisodeWriter {

  EpisodeRun write(StudySession session);
}
