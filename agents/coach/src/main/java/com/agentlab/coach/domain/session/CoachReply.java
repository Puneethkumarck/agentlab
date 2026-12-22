package com.agentlab.coach.domain.session;

import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public record CoachReply(String text, List<String> concepts, @Nullable String missingPart) {

  private static final Pattern END_OF_SENTENCE = Pattern.compile("[.!?\\s]+$");

  public CoachReply {
    concepts = List.copyOf(concepts);
  }

  public static CoachReply answered(String text, List<String> concepts) {
    return new CoachReply(text, concepts, null);
  }

  public static CoachReply outsideTheCourse(String missingPart) {
    return new CoachReply(
        "The course does not cover this: %s."
            .formatted(END_OF_SENTENCE.matcher(missingPart).replaceFirst("")),
        List.of(),
        missingPart);
  }

  public RunOutcome outcome() {
    return missingPart == null ? RunOutcome.ANSWERED : RunOutcome.NOT_FOUND;
  }
}
