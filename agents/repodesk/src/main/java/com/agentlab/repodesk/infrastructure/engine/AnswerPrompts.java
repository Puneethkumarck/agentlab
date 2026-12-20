package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.answer.FinishNoticeAdvisor;
import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.ThreadExcerpt;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AnswerPrompts {

  private static final String SYSTEM_PROMPT = "repodesk-system";
  private static final String QUESTION_PROMPT = "repodesk-question";

  private static final String THREAD_PROMPT = "repodesk-thread";
  private static final String FINISH_SOON_PROMPT = "repodesk-finish-soon";
  private static final String FINISH_NOW_PROMPT = "repodesk-finish-now";
  private static final Pattern PLACEHOLDER = Pattern.compile("%([A-Z_]+)%");

  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);
  private static final DateTimeFormatter NOW =
      DateTimeFormatter.ofPattern("EEEE yyyy-MM-dd HH:mm 'UTC'", Locale.ENGLISH)
          .withZone(ZoneOffset.UTC);

  private final PromptRegistry prompts;
  private final RepodeskProperties properties;
  private final Clock clock;

  String system() {
    return filled(
        SYSTEM_PROMPT,
        properties.prompt().systemVersion(),
        Map.of(
            "MAX_STEPS", Integer.toString(properties.run().maxSteps()),
            "REPOSITORY", properties.repository(),
            "OLD_PLANS", properties.oldPlans(),
            "EVAL_WORKFLOW", properties.evals().workflow(),
            "EVAL_JOB", properties.evals().job()));
  }

  QuestionPrompt user(Question question) {
    var thread = question.thread();
    if (thread == null) {
      return user(question.withoutMentions(), "", "");
    }
    var excerpt =
        ThreadExcerpt.of(
            question,
            thread,
            properties.thread().maxChars(),
            text -> Fence.escape(text.toString()).length());
    var messages = messages(excerpt);
    var introduced =
        filled(
            THREAD_PROMPT,
            properties.prompt().threadVersion(),
            Map.of("MESSAGES", messages, "ASKER", excerpt.asker()));
    return user(excerpt.question(), introduced + "\n", messages);
  }

  private QuestionPrompt user(String question, String thread, String messages) {
    var now = clock.instant();
    var text =
        filled(
            QUESTION_PROMPT,
            properties.prompt().questionVersion(),
            Map.of(
                "NOW", NOW.format(now),
                "YESTERDAY", DAY.format(now.minus(1, ChronoUnit.DAYS)),
                "THREAD", thread,
                "QUESTION", Fence.escape(question)));
    return new QuestionPrompt(text, messages, question);
  }

  FinishNoticeAdvisor finishNotice() {
    var version = properties.prompt().finishVersion();
    return new FinishNoticeAdvisor(
        prompts.load(FINISH_SOON_PROMPT, version).text(),
        prompts.load(FINISH_NOW_PROMPT, version).text());
  }

  String versions() {
    var versions = properties.prompt();
    return "%s@%s,%s@%s,%s@%s,%s@%s,%s@%s"
        .formatted(
            SYSTEM_PROMPT, versions.systemVersion(),
            QUESTION_PROMPT, versions.questionVersion(),
            THREAD_PROMPT, versions.threadVersion(),
            FINISH_SOON_PROMPT, versions.finishVersion(),
            FINISH_NOW_PROMPT, versions.finishVersion());
  }

  private static String messages(ThreadExcerpt excerpt) {
    var messages =
        excerpt.lines().stream()
            .map(AnswerPrompts::message)
            .collect(Collectors.toCollection(ArrayList::new));
    if (excerpt.leftOut() > 0) {
      messages.add(1, "[left out here: %d]".formatted(excerpt.leftOut()));
    }
    return String.join("\n", messages);
  }

  private static String message(ThreadExcerpt.Line line) {
    var name = line.cut() == null ? line.writer() : line.writer() + ", cut: " + line.cut();
    return Fence.wrap("message", name, line.text());
  }

  private String filled(String prompt, String version, Map<String, String> values) {
    return PLACEHOLDER
        .matcher(prompts.load(prompt, version).text())
        .replaceAll(match -> Matcher.quoteReplacement(values.get(match.group(1))));
  }
}
