package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunId;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class FrameworkLoopResearchAdapter implements ResearchEngine {

  static final String SYSTEM_PROMPT = "research-system";
  static final String QUESTION_PROMPT = "research-question";
  private static final String QUESTION_SLOT = "%QUESTION%";

  private final ChatClient chatClient;
  private final PromptRegistry prompts;
  private final ModelOptionsFactory options;
  private final ExchangeRateTool exchangeRateTool;
  private final FinalAnswerTool finalAnswerTool;
  private final ReportValidator validator;
  private final ResearchProperties properties;

  @Override
  public ResearchResult research(Question question) {
    var run = new ResearchRun(RunId.random());
    var system = prompts.load(SYSTEM_PROMPT, properties.prompt().systemVersion());
    var user = prompts.load(QUESTION_PROMPT, properties.prompt().questionVersion());
    log.info("run {} prompt {}@{}", run.id(), system.id(), system.version());
    chatClient
        .prompt()
        .system(system.text())
        .user(user.text().replace(QUESTION_SLOT, question.text()))
        .options(options.forResearch())
        .tools(exchangeRateTool, finalAnswerTool)
        .toolContext(run.asToolContext())
        .call()
        .chatResponse();
    return run.finalAnswer()
        .map(answer -> toResult(run, answer))
        .orElseGet(() -> ResearchResult.invalidAnswer(run.id()));
  }

  private ResearchResult toResult(ResearchRun run, FinalAnswer answer) {
    var sources = run.sources().all();
    if (!validator.validate(answer, sources).isValid()) {
      return ResearchResult.invalidAnswer(run.id());
    }
    return ResearchResult.answered(
        run.id(), new ResearchReport(answer.answer(), answer.citations(), sources));
  }
}
