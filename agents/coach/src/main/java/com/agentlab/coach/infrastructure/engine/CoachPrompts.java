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

import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CoachPrompts {

  private static final String SYSTEM = "coach-system";
  private static final String TURN = "coach-turn";
  private static final String SUMMARY = "coach-summary";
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
    var head = template.substring(0, template.indexOf(MESSAGE_SLOT));
    var tail = template.substring(template.indexOf(MESSAGE_SLOT) + MESSAGE_SLOT.length());
    return head.replace(TURNS_SLOT, earlierTurns(session)) + said(message) + tail;
  }

  String earlierTurns(StudySession session) {
    return turns(session, session.shownTurns(), true);
  }

  List<Message> summary(StudySession session, List<Turn> older) {
    return List.of(
        new SystemMessage(prompts.load(SUMMARY, properties.prompt().summaryVersion()).text()),
        new UserMessage(tagged("earlier_turns", turns(session, older, false))));
  }

  String versions() {
    return "%s@%s,%s@%s,%s@%s"
        .formatted(
            SYSTEM,
            properties.prompt().systemVersion(),
            TURN,
            properties.prompt().turnVersion(),
            SUMMARY,
            properties.prompt().summaryVersion());
  }

  private static String line(Concept concept) {
    var needs = concept.needs().isEmpty() ? "" : ", needs " + String.join(", ", concept.needs());
    return "- %s: %s%s".formatted(concept.id(), concept.title(), needs);
  }

  private static String turns(StudySession session, List<Turn> turns, boolean withMaterial) {
    var summary = session.summary();
    var summarised =
        summary == null
            ? Stream.<String>empty()
            : Stream.of(
                tagged(
                    "summary up_to_turn=\"%d\"".formatted(summary.lastTurn()),
                    fenced("text", summary.text()) + concepts(session.summarisedConcepts())));
    return Stream.concat(summarised, turns.stream().map(turn -> earlier(turn, withMaterial)))
        .collect(joining("\n"));
  }

  private static String earlier(Turn turn, boolean withMaterial) {
    var message = turn.message();
    return tagged(
        "turn number=\"%d\"".formatted(turn.number()),
        (withMaterial ? said(message) : fenced("message", message.text()))
            + "\n"
            + fenced("coach_reply", turn.reply().text())
            + concepts(turn.reply().concepts()));
  }

  private static String said(LearnerMessage message) {
    var material = message.material();
    return fenced("message", message.text())
        + (material == null ? "" : "\n" + fenced("material", material));
  }

  private static String concepts(Collection<String> used) {
    return used.isEmpty() ? "" : "\n" + fenced("concepts_used", String.join(", ", used));
  }

  private static String fenced(String tag, String text) {
    return tagged(tag, Fence.escape(text));
  }

  private static String tagged(String tag, String content) {
    return "<%s>\n%s\n</%s>".formatted(tag, content, tag.split(" ", 2)[0]);
  }
}
