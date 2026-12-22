package com.agentlab.coach.domain.session;

import static java.util.stream.Collectors.toCollection;

import com.agentlab.coach.domain.exceptions.TurnNotFoundException;

import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record StudySession(
    UUID id,
    Learner learner,
    Instant openedAt,
    @Nullable Instant closedAt,
    List<Turn> turns,
    List<Summary> summaries,
    @Nullable ForkPoint forkedFrom) {

  public StudySession {
    turns = List.copyOf(turns);
    summaries = List.copyOf(summaries);
    if (!summaries.isEmpty() && summaries.getLast().lastTurn() >= turns.size()) {
      throw new IllegalArgumentException(
          "A summary up to turn %d leaves none of %d turns to show"
              .formatted(summaries.getLast().lastTurn(), turns.size()));
    }
  }

  public Optional<Summary> summary() {
    return summaries.isEmpty() ? Optional.empty() : Optional.of(summaries.getLast());
  }

  public StudySession summarisedBy(Summary summary) {
    return toBuilder()
        .summaries(Stream.concat(summaries.stream(), Stream.of(summary)).toList())
        .build();
  }

  public boolean hasTurnsOfItsOwn() {
    return turns.size() > (forkedFrom == null ? 0 : forkedFrom.turn());
  }

  public int nextTurnNumber() {
    return turns.size() + 1;
  }

  public StudySession forkedAfter(int turn, UUID forkId, Instant now) {
    if (turn < 1 || turn > turns.size()) {
      throw TurnNotFoundException.of(id, turn);
    }
    return StudySession.builder()
        .id(forkId)
        .learner(learner)
        .openedAt(now)
        .turns(turns.subList(0, turn))
        .summaries(summaries.stream().filter(summary -> summary.lastTurn() < turn).toList())
        .forkedFrom(new ForkPoint(id, turn))
        .build();
  }

  public Set<String> usedConcepts() {
    return conceptsOf(turns);
  }

  public Set<String> summarisedConcepts() {
    return conceptsOf(turns.subList(0, summarisedTurns()));
  }

  public List<Turn> shownTurns() {
    return turns.subList(summarisedTurns(), turns.size());
  }

  public List<Turn> shownBeforeTheLast(int kept) {
    var shown = shownTurns();
    return shown.subList(0, Math.max(0, shown.size() - kept));
  }

  private int summarisedTurns() {
    return summary().map(Summary::lastTurn).orElse(0);
  }

  private static Set<String> conceptsOf(List<Turn> turns) {
    return turns.stream()
        .flatMap(turn -> turn.reply().concepts().stream())
        .collect(toCollection(TreeSet::new));
  }
}
