package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.tool.AgentTools;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LoopRequests {

  private static final FinalAnswerReminderAdvisor REMINDER =
      new FinalAnswerReminderAdvisor(new FinalAnswerReminder(RegulationToolErrors.FINAL_ANSWER));
  private static final RunBudgetAdvisor RUN_BUDGET = new RunBudgetAdvisor();

  private final ChatClient chatClient;
  private final RegulationPrompts prompts;
  private final ModelOptionsFactory options;
  private final RegulationTools tools;
  private final GuardAdvisor guard;

  List<Message> firstMessages(AnswerRunContext run) {
    return List.of(
        new SystemMessage(prompts.system()),
        new UserMessage(prompts.user(run.question(), run.acts())));
  }

  ChatClientRequestSpec toAsk(AnswerRunContext run, List<Message> messages) {
    return AgentTools.passTo(chatClient.prompt(), tools.getToolCallbacks())
        .messages(messages)
        .options(options.forAnswers())
        .toolContext(run.asToolContext())
        .advisors(spec ->
            spec.advisors(REMINDER, guard, RUN_BUDGET)
                .param(GuardAdvisor.INPUT, run.question().text()));
  }

  Prompt toLookUp(AnswerRunContext run, List<Message> messages) {
    return new Prompt(
        messages,
        options
            .forAnswers()
            .toolCallbacks(List.of(tools.getToolCallbacks()))
            .toolContext(run.asToolContext())
            .build());
  }
}
