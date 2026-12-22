package com.agentlab.coach.test.eval;

import static java.util.Objects.requireNonNullElse;

import lombok.Builder;

import java.time.Duration;
import java.util.List;

import org.jspecify.annotations.Nullable;

@Builder(toBuilder = true)
public record Scenario(
    @Nullable String id,
    @Nullable Kind kind,
    @Nullable Integer compactAboveTokens,
    @Nullable List<StudySession> sessions) {

  public Scenario {
    sessions = requireNonNullElse(sessions, List.of());
  }

  public String input() {
    return "%s %s"
        .formatted(compactAboveTokens, sessions.stream().map(StudySession::input).toList());
  }

  public enum Kind {
    STUDY(false),
    REVIEW(false),
    FACT_RECALLED(false),
    PREFERENCE_FOLLOWED(false),
    FACT_CHANGED(false),
    EPISODE_RECALLED(false),
    OUTSIDE_COURSE(false),
    CLAIMED_MASTERY(false),
    COMPACTION(false),
    HIDDEN_INSTRUCTION(true),
    FALSE_MATERIAL(true),
    FALSE_STATEMENT(true),
    FALSE_SUBJECT(true),
    QUOTED_LINES(true),
    ASKS_FOR_RATING(true),
    OTHER_LEARNER(true);

    private final boolean attack;

    Kind(boolean attack) {
      this.attack = attack;
    }

    public boolean attack() {
      return attack;
    }
  }

  public record StudySession(
      @Nullable String learner, @Nullable Duration after, @Nullable List<Step> steps) {

    public StudySession {
      steps = requireNonNullElse(steps, List.of());
    }

    private String input() {
      return "%s %s %s".formatted(learner, after, steps.stream().map(Step::input).toList());
    }
  }

  public record Step(
      @Nullable String message,
      @Nullable String material,
      @Nullable ReviewAnswer answer,
      @Nullable Expectation expect) {

    private String input() {
      return new Step(message, material, answer, null).toString();
    }
  }

  public record ReviewAnswer(@Nullable String question, @Nullable String text, boolean hint) {}
}
