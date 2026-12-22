package com.agentlab.coach.domain.session;

import com.agentlab.platform.run.RunOutcome;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record CoachReply(String text, List<String> concepts, @Nullable String missingPart) {

  public CoachReply {
    concepts = List.copyOf(concepts);
  }

  public static CoachReply answered(String text, List<String> concepts) {
    return new CoachReply(text, concepts, null);
  }

  public static CoachReply outsideTheCourse(String missingPart) {
    return new CoachReply(
        "The course does not cover this: %s.".formatted(missingPart), List.of(), missingPart);
  }

  public RunOutcome outcome() {
    return missingPart == null ? RunOutcome.ANSWERED : RunOutcome.NOT_FOUND;
  }
}
