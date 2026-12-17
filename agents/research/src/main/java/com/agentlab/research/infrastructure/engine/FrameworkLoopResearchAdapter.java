package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.run.RunId;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exceptions.ModelServerException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.report.ResearchReport;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;

import com.anthropic.errors.AnthropicException;
import com.openai.errors.OpenAIException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Slf4j
@Component
@RequiredArgsConstructor
public class FrameworkLoopResearchAdapter implements ResearchEngine {

  static final String SYSTEM_PROMPT = "research-system";
  static final String QUESTION_PROMPT = "research-question";
  static final String TODAY_SLOT = "%TODAY%";
  private static final FinalAnswerReminderAdvisor REMINDER = new FinalAnswerReminderAdvisor();
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();
  private static final String QUESTION_SLOT = "%QUESTION%";

  private final ChatClient chatClient;
  private final PromptRegistry prompts;
  private final ModelOptionsFactory options;
  private final ExchangeRateTool exchangeRateTool;
  private final WikipediaTools wikipediaTools;
  private final WeatherTool weatherTool;
  private final Clock clock;
  private final FinalAnswerTool finalAnswerTool;
  private final ReportValidator validator;
  private final ResearchProperties properties;

  @Override
  public ResearchRun research(Question question) {
    var run = ResearchRunContext.start(RunId.random(), properties.run().budget());
    var system = prompts.load(SYSTEM_PROMPT, properties.prompt().systemVersion());
    var user = prompts.load(QUESTION_PROMPT, properties.prompt().questionVersion());
    log.info(
        "run {} prompts {}@{} {}@{}",
        run.id(),
        system.id(),
        system.version(),
        user.id(),
        user.version());
    try {
      chatClient
          .prompt()
          .system(system.text())
          .user(
              user.text()
                  .replace(QUESTION_SLOT, fenced(question.text()))
                  .replace(
                      TODAY_SLOT, LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC).toString()))
          .options(options.forResearch())
          .tools(exchangeRateTool, wikipediaTools, weatherTool, finalAnswerTool.callback())
          .toolContext(run.asToolContext())
          .advisors(REMINDER, RUN_BUDGET)
          .call()
          .chatResponse();
    } catch (AnthropicException | OpenAIException | RestClientException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    var stop = run.stopOutcome();
    if (stop.isPresent()) {
      return new ResearchRun.Stopped(run.id(), stop.get());
    }
    return run.finalAnswer()
        .<ResearchRun>map(answer -> toRun(run, answer))
        .orElseGet(() -> new ResearchRun.InvalidAnswer(run.id()));
  }

  private static String fenced(String text) {
    return text.replace("<", "&lt;").replace(">", "&gt;");
  }

  private ResearchRun toRun(ResearchRunContext run, FinalAnswer answer) {
    var sources = run.sources().all();
    if (!validator.validate(answer, sources).isValid()) {
      return new ResearchRun.InvalidAnswer(run.id());
    }
    if (answer.missingPart() != null) {
      return new ResearchRun.NotFound(run.id(), answer.missingPart());
    }
    return new ResearchRun.Answered(
        run.id(), new ResearchReport(answer.answer(), answer.citations(), sources));
  }
}
