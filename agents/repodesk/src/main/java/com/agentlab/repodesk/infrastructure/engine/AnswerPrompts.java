package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Question;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AnswerPrompts {

  private static final String SYSTEM_PROMPT = "repodesk-system";
  private static final String QUESTION_PROMPT = "repodesk-question";

  private final PromptRegistry prompts;
  private final RepodeskProperties properties;

  String system() {
    return prompts
        .load(SYSTEM_PROMPT, properties.prompt().systemVersion())
        .text()
        .replace("%REPOSITORY%", properties.repository())
        .replace("%OLD_PLANS%", properties.oldPlans());
  }

  String user(Question question) {
    return prompts
        .load(QUESTION_PROMPT, properties.prompt().questionVersion())
        .text()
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
