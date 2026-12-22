package com.agentlab.coach.domain.turn;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
public class ReplyValidator {

  static final int MAX_MISSING_PART_CHARS = 200;

  public List<String> problems(FinalReply reply, GivenConcepts given, int step) {
    var problems = new ArrayList<String>();
    var missingPart = reply.missingPart();
    if (reply.text() == null && missingPart == null) {
      problems.add("The answer has neither reply nor notFound");
    }
    if (reply.text() != null && missingPart != null) {
      problems.add("The answer has both a reply and notFound; give one of them");
    }
    if (missingPart != null && !reply.concepts().isEmpty()) {
      problems.add("notFound goes without concepts");
    }
    if (missingPart != null && missingPart.length() > MAX_MISSING_PART_CHARS) {
      problems.add(
          "notFound is longer than %d characters; name the part in a few words"
              .formatted(MAX_MISSING_PART_CHARS));
    }
    if (Stream.of(reply.text(), missingPart)
        .filter(Objects::nonNull)
        .anyMatch(text -> text.indexOf('\0') >= 0)) {
      problems.add("The answer holds a NUL character");
    }
    reply.concepts().stream()
        .filter(concept -> !given.before(step, concept))
        .map(concept ->
            "concepts names \"%s\", which you did not read before this answer and no earlier turn used"
                .formatted(concept))
        .forEach(problems::add);
    return List.copyOf(problems);
  }
}
