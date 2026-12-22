package com.agentlab.coach.infrastructure.engine;

import static java.util.stream.Collectors.joining;

import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CoachPrompts {

  private static final String SYSTEM = "coach-system";
  private static final String TURN = "coach-turn";
  private static final String COURSE_SLOT = "%COURSE%";
  private static final String CONCEPTS_SLOT = "%CONCEPTS%";
  private static final String TURNS_SLOT = "%EARLIER_TURNS%";
  private static final String MESSAGE_SLOT = "%MESSAGE%";

  private final PromptRegistry prompts;
  private final TurnProperties properties;
  private final Course course;

  String system() {
    return prompts
        .load(SYSTEM, properties.prompt().systemVersion())
        .text()
        .replace(COURSE_SLOT, course.title())
        .replace(
            CONCEPTS_SLOT,
            course.concepts().stream().map(CoachPrompts::line).collect(joining("\n")));
  }

  String user(StudySession session, LearnerMessage message) {
    var template = prompts.load(TURN, properties.prompt().turnVersion()).text();
    var turns = session.turns().stream().map(CoachPrompts::earlier).collect(joining("\n"));
    var head = template.substring(0, template.indexOf(MESSAGE_SLOT));
    var tail = template.substring(template.indexOf(MESSAGE_SLOT) + MESSAGE_SLOT.length());
    return head.replace(TURNS_SLOT, turns) + said(message) + tail;
  }

  String versions() {
    return "%s@%s,%s@%s"
        .formatted(
            SYSTEM, properties.prompt().systemVersion(), TURN, properties.prompt().turnVersion());
  }

  private static String line(Concept concept) {
    var needs = concept.needs().isEmpty() ? "" : ", needs " + String.join(", ", concept.needs());
    return "- %s: %s%s".formatted(concept.id(), concept.title(), needs);
  }

  private static String earlier(Turn turn) {
    var concepts = turn.reply().concepts();
    return "<turn number=\"%d\">\n%s\n%s\n</turn>"
        .formatted(
            turn.number(),
            said(turn.message()),
            fenced("coach_reply", turn.reply().text())
                + (concepts.isEmpty()
                    ? ""
                    : "\n" + fenced("concepts_used", String.join(", ", concepts))));
  }

  private static String said(LearnerMessage message) {
    return fenced("message", message.text()) + optional("material", message.material());
  }

  private static String optional(String tag, @Nullable String text) {
    return text == null ? "" : "\n" + fenced(tag, text);
  }

  private static String fenced(String tag, String text) {
    return "<%s>\n%s\n</%s>".formatted(tag, Fence.escape(text), tag);
  }
}
