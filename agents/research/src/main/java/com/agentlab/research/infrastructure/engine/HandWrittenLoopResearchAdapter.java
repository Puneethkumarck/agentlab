package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.advisor.ModelReplies;
import com.agentlab.platform.run.RunId;
import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.exceptions.ModelServerException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;

import com.anthropic.errors.AnthropicException;
import com.openai.errors.OpenAIException;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class HandWrittenLoopResearchAdapter implements ResearchEngine {

  private static final String REMINDER =
      RepairingToolCallingManager.error(
          FinalAnswerReminderAdvisor.NO_FINAL_ANSWER, FinalAnswerReminderAdvisor.FIX);

  private final ChatClient chatClient;
  private final ResearchPrompts prompts;
  private final ModelOptionsFactory options;
  private final ExchangeRateTool exchangeRateTool;
  private final WikipediaTools wikipediaTools;
  private final WeatherTool weatherTool;
  private final FinalAnswerTool finalAnswerTool;
  private final ToolCallingManager toolCallingManager;
  private final ReportValidator validator;
  private final ResearchProperties properties;

  @Override
  public ResearchRun research(Question question) {
    var run = ResearchRunContext.start(RunId.random(), properties.run().budget());
    var rendered = prompts.render(run.id(), question);
    var tools =
        new ArrayList<>(List.of(ToolCallbacks.from(exchangeRateTool, wikipediaTools, weatherTool)));
    tools.add(finalAnswerTool.callback());
    var chatOptions =
        options.forResearch().toolCallbacks(tools).toolContext(run.asToolContext()).build();
    List<Message> messages =
        new ArrayList<>(
            List.of(new SystemMessage(rendered.system()), new UserMessage(rendered.user())));
    try {
      while (run.platform().beforeModelCall().isEmpty()) {
        var prompt = new Prompt(messages, chatOptions);
        var reply =
            chatClient
                .prompt(prompt)
                .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
                .call()
                .chatResponse();
        if (run.platform()
            .afterModelCall(ModelReplies.tokens(reply), ModelReplies.step(reply))
            .isPresent()) {
          break;
        }
        if (reply == null || !reply.hasToolCalls()) {
          if (run.finalAnswer().isPresent() || !run.startRepair()) {
            break;
          }
          messages = new ArrayList<>(messages);
          if (reply != null) {
            messages.add(reply.getResult().getOutput());
          }
          messages.add(new UserMessage(REMINDER));
          continue;
        }
        var result = toolCallingManager.executeToolCalls(prompt, reply);
        messages = result.conversationHistory();
        if (result.returnDirect()) {
          break;
        }
      }
    } catch (AnthropicException | OpenAIException | RestClientException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
    return run.outcome(validator);
  }
}
