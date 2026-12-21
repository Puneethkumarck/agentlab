package com.agentlab.repodesk.infrastructure.client.typesafe;

import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.ScreeningDecision;

import java.util.Arrays;
import java.util.Locale;

import org.springframework.ai.decision.question.ChoiceQuestion;

record ScreeningQuestion(String prompt, ChoiceQuestion choice) {

  private static final String PROMPT = "repodesk-screening";
  private static final String SECTION = "\n## ";

  static ScreeningQuestion of(PromptRegistry prompts, RepodeskProperties properties) {
    var version = properties.prompt().screeningVersion();
    var sections =
        prompts
            .load(PROMPT, version)
            .text()
            .replace("%REPOSITORY%", properties.repository())
            .split(SECTION, -1);
    var choice = ChoiceQuestion.builder().text(sections[0].strip());
    Arrays.stream(sections)
        .skip(1)
        .map(section -> section.split("\n", 2))
        .forEach(section -> choice.option(option(section[0]), section[1].strip()));
    return new ScreeningQuestion(PROMPT + "@" + version, choice.build());
  }

  static ScreeningDecision decision(String option) {
    return ScreeningDecision.valueOf(option.toUpperCase(Locale.ROOT));
  }

  static String option(ScreeningDecision decision) {
    return decision.name().toLowerCase(Locale.ROOT);
  }

  private static String option(String heading) {
    return option(decision(heading.strip()));
  }
}
