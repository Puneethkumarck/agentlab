package com.agentlab.coach.infrastructure.engine;

import static java.util.stream.Collectors.joining;

import com.agentlab.coach.application.config.EpisodeProperties;
import com.agentlab.coach.application.config.MarkingProperties;
import com.agentlab.coach.application.config.TurnProperties;
import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.memory.CurrentMemories;
import com.agentlab.coach.domain.memory.NewMemory;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.coach.domain.turn.Remembered;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;

import lombok.RequiredArgsConstructor;

import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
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
  private static final String MEMORY_CHECK = "coach-memory-check";
  private static final String MARKING = "coach-marking";
  private static final String EPISODE = "coach-episode";
  private static final Pattern SLOT =
      Pattern.compile("%(MEMORIES|LAST_SESSION|EARLIER_TURNS|MESSAGE)%");

  private final PromptRegistry prompts;
  private final TurnProperties properties;
  private final MarkingProperties marking;
  private final EpisodeProperties episodes;
  private final Course course;

  String system() {
    return aboutTheCourse(SYSTEM, properties.prompt().systemVersion());
  }

  private String aboutTheCourse(String prompt, String version) {
    return prompts
        .load(prompt, version)
        .text()
        .replace(COURSE_SLOT, course.title())
        .replace(
            CONCEPTS_SLOT,
            course.concepts().stream().map(CoachPrompts::line).collect(joining("\n")));
  }

  String user(StudySession session, Remembered remembered, LearnerMessage message) {
    var parts =
        Map.of(
            "MEMORIES", remembered(remembered.memories()),
            "LAST_SESSION", lastSession(remembered.lastSession()),
            "EARLIER_TURNS", earlierTurns(session),
            "MESSAGE", said(message));
    return SLOT.matcher(prompts.load(TURN, properties.prompt().turnVersion()).text())
        .replaceAll(slot -> Matcher.quoteReplacement(parts.get(slot.group(1))));
  }

  String earlierTurns(StudySession session) {
    return turns(session, session.shownTurns(), true);
  }

  List<Message> summary(StudySession session, List<Turn> older) {
    return List.of(
        new SystemMessage(prompts.load(SUMMARY, properties.prompt().summaryVersion()).text()),
        new UserMessage(tagged("earlier_turns", turns(session, older, false))));
  }

  List<Message> episode(StudySession session) {
    return List.of(
        new SystemMessage(aboutTheCourse(EPISODE, episodes.promptVersion())),
        new UserMessage(tagged("session", turns(session, session.shownTurns(), false))));
  }

  String episodeVersion() {
    return EPISODE + "@" + episodes.promptVersion();
  }

  List<Message> memoryCheck(List<NewMemory> memories) {
    var proposals =
        IntStream.range(0, memories.size())
            .mapToObj(index ->
                tagged(
                    "proposal number=\"%d\"".formatted(index + 1),
                    fenced("quote", memories.get(index).quote())
                        + "\n"
                        + fenced("statement", memories.get(index).statement())))
            .collect(joining("\n"));
    return List.of(
        new SystemMessage(
            prompts.load(MEMORY_CHECK, properties.prompt().memoryCheckVersion()).text()),
        new UserMessage(tagged("proposals", proposals)));
  }

  List<Message> marking(Question question, String answer) {
    var keyPoints =
        IntStream.range(0, question.keyPoints().size())
            .mapToObj(index ->
                fenced(
                    "key_point number=\"%d\"".formatted(index + 1),
                    question.keyPoints().get(index)))
            .collect(joining("\n"));
    return List.of(
        new SystemMessage(
            prompts
                .load(MARKING, marking.promptVersion())
                .text()
                .replace(COURSE_SLOT, course.title())),
        new UserMessage(
            String.join(
                "\n",
                fenced("question", question.text()),
                tagged("key_points", keyPoints),
                fenced("answer", answer))));
  }

  String markingVersion() {
    return MARKING + "@" + marking.promptVersion();
  }

  String versions() {
    return "%s@%s,%s@%s,%s@%s,%s@%s"
        .formatted(
            SYSTEM,
            properties.prompt().systemVersion(),
            TURN,
            properties.prompt().turnVersion(),
            SUMMARY,
            properties.prompt().summaryVersion(),
            MEMORY_CHECK,
            properties.prompt().memoryCheckVersion());
  }

  private static String line(Concept concept) {
    var needs = concept.needs().isEmpty() ? "" : ", needs " + String.join(", ", concept.needs());
    return "- %s: %s%s".formatted(concept.id(), concept.title(), needs);
  }

  private static String remembered(CurrentMemories memories) {
    return memories.shown().stream()
        .map(shown ->
            tagged(
                "memory id=\"%s\" kind=\"%s\" since=\"%s\""
                    .formatted(
                        shown.label(),
                        shown.memory().kind().name().toLowerCase(Locale.ROOT),
                        shown.memory().rememberedAt().atOffset(ZoneOffset.UTC).toLocalDate()),
                Fence.escape(shown.memory().statement())))
        .collect(joining("\n"));
  }

  private static String lastSession(@Nullable Episode episode) {
    return episode == null
        ? ""
        : tagged(
            "episode closed=\"%s\""
                .formatted(episode.closedAt().atOffset(ZoneOffset.UTC).toLocalDate()),
            String.join(
                "\n",
                fenced("concepts", String.join(", ", episode.concepts())),
                fenced("hard", episode.hard()),
                fenced("next_step", episode.nextStep())));
  }

  private static String turns(StudySession session, List<Turn> turns, boolean withMaterial) {
    var summarised =
        session.summary().stream()
            .map(summary ->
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
