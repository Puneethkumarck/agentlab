package com.agentlab.coach.domain.session;

import static java.util.stream.Collectors.toUnmodifiableSet;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record StudySession(
    UUID id, Learner learner, Instant openedAt, @Nullable Instant closedAt, List<Turn> turns) {

  public StudySession {
    turns = List.copyOf(turns);
  }

  public int nextTurnNumber() {
    return turns.size() + 1;
  }

  public Set<String> usedConcepts() {
    return turns.stream()
        .flatMap(turn -> turn.reply().concepts().stream())
        .collect(toUnmodifiableSet());
  }
}
