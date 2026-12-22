package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.CitableActs;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.corpus.ActDetails;

import lombok.RequiredArgsConstructor;

import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RegulationPrompts {

  private static final String SYSTEM = "regulation-system";
  private static final String QUESTION = "regulation-question";
  private static final String ACTS_SLOT = "%ACTS%";
  private static final String QUESTION_SLOT = "%QUESTION%";

  private final PromptRegistry prompts;
  private final AnswerProperties properties;

  String system() {
    return prompts.load(SYSTEM, properties.prompt().systemVersion()).text();
  }

  String user(Question question, CitableActs acts) {
    var usable =
        acts.acts().stream()
            .filter(act -> question.mayUse(act.key()))
            .map(RegulationPrompts::line)
            .collect(Collectors.joining("\n"));
    return prompts
        .load(QUESTION, properties.prompt().questionVersion())
        .text()
        .replace(ACTS_SLOT, usable)
        .replace(QUESTION_SLOT, Fence.escape(question.text()));
  }

  String versions() {
    return "%s@%s,%s@%s"
        .formatted(
            SYSTEM,
            properties.prompt().systemVersion(),
            QUESTION,
            properties.prompt().questionVersion());
  }

  private static String line(ActDetails act) {
    return "- %s: %s, %s, as of %s"
        .formatted(act.key(), act.shortName(), act.title(), act.version());
  }
}
