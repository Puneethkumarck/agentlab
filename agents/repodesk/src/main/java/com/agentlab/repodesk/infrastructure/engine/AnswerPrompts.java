package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Question;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AnswerPrompts {

  private static final String SYSTEM_PROMPT = "repodesk-system";
  private static final String QUESTION_PROMPT = "repodesk-question";

  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);
  private static final DateTimeFormatter NOW =
      DateTimeFormatter.ofPattern("EEEE yyyy-MM-dd HH:mm 'UTC'", Locale.ENGLISH)
          .withZone(ZoneOffset.UTC);

  private final PromptRegistry prompts;
  private final RepodeskProperties properties;
  private final Clock clock;

  String system() {
    return prompts
        .load(SYSTEM_PROMPT, properties.prompt().systemVersion())
        .text()
        .replace("%REPOSITORY%", properties.repository())
        .replace("%OLD_PLANS%", properties.oldPlans())
        .replace("%EVAL_WORKFLOW%", properties.evals().workflow())
        .replace("%EVAL_JOB%", properties.evals().job());
  }

  String user(Question question) {
    var now = clock.instant();
    return prompts
        .load(QUESTION_PROMPT, properties.prompt().questionVersion())
        .text()
        .replace("%NOW%", NOW.format(now))
        .replace("%YESTERDAY%", DAY.format(now.minus(1, ChronoUnit.DAYS)))
        .replace("%QUESTION%", Fence.escape(question.text()));
  }

  String versions() {
    return "%s@%s,%s@%s"
        .formatted(
            SYSTEM_PROMPT,
            properties.prompt().systemVersion(),
            QUESTION_PROMPT,
            properties.prompt().questionVersion());
  }
}
