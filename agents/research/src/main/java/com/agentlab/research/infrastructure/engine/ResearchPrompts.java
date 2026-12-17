package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunId;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.question.Question;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class ResearchPrompts {

  static final String SYSTEM_PROMPT = "research-system";
  static final String QUESTION_PROMPT = "research-question";
  static final String TODAY_SLOT = "%TODAY%";
  private static final String QUESTION_SLOT = "%QUESTION%";

  private final PromptRegistry prompts;
  private final Clock clock;
  private final ResearchProperties properties;

  Rendered render(RunId runId, Question question) {
    var system = prompts.load(SYSTEM_PROMPT, properties.prompt().systemVersion());
    var user = prompts.load(QUESTION_PROMPT, properties.prompt().questionVersion());
    log.info(
        "run {} prompts {}@{} {}@{}",
        runId,
        system.id(),
        system.version(),
        user.id(),
        user.version());
    return new Rendered(
        system.text(),
        user.text()
            .replace(QUESTION_SLOT, Fence.escape(question.text()))
            .replace(TODAY_SLOT, LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC).toString()));
  }

  String versions() {
    return SYSTEM_PROMPT
        + "@"
        + properties.prompt().systemVersion()
        + ","
        + QUESTION_PROMPT
        + "@"
        + properties.prompt().questionVersion();
  }

  record Rendered(String system, String user) {}
}
