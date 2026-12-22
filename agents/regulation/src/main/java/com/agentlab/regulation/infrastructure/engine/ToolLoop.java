package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.tool.AgentTools;
import com.agentlab.regulation.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ToolLoop {

  private static final FinalAnswerReminderAdvisor REMINDER =
      new FinalAnswerReminderAdvisor(new FinalAnswerReminder(RegulationToolErrors.FINAL_ANSWER));
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final RegulationTools tools;
  private final GuardAdvisor guard;

  AnswerRun answer(AnswerRunContext run) {
    AgentTools.passTo(chatClient.prompt(), tools.getToolCallbacks())
        .system(prompts.system())
        .user(prompts.user(run.question(), run.acts()))
        .options(options.forAnswers())
        .toolContext(run.asToolContext())
        .advisors(spec ->
            spec.advisors(REMINDER, guard, RUN_BUDGET)
                .param(GuardAdvisor.INPUT, run.question().text()))
        .call()
        .chatResponse();
    return run.outcome();
  }
}
