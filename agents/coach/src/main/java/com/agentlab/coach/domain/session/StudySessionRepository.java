package com.agentlab.coach.domain.session;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public interface StudySessionRepository {

  StudySession open(Learner learner);

  Optional<StudySession> read(Learner learner, UUID id);

  Optional<StudySession> fork(Learner learner, UUID id, int afterTurn);

  Optional<StudySession> close(Learner learner, UUID id);

  List<StudySession> takeWithoutEpisode(Learner learner);

  List<StudySession> takeWithUntriedEpisode(Learner learner);

  Optional<HeldSession> hold(Learner learner, UUID id, Duration lease);

  void store(HeldSession held, @Nullable Summary summary, Turn turn);

  void release(HeldSession held);

  void deleteAll(Learner learner);
}
