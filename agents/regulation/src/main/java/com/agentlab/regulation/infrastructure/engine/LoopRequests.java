package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.answer.FinalAnswerReminder;
import com.agentlab.platform.answer.FinalAnswerReminderAdvisor;
import com.agentlab.platform.tool.AgentTools;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LoopRequests {

  private static final FinalAnswerReminder REMINDER =
      new FinalAnswerReminder(RegulationToolErrors.FINAL_ANSWER);
  private static final FinalAnswerReminderAdvisor REMINDING =
      new FinalAnswerReminderAdvisor(REMINDER);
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
    return prompt(run, messages)
        .advisors(spec ->
            spec.advisors(REMINDING, guard, RUN_BUDGET)
                .param(GuardAdvisor.INPUT, run.question().text()));
  }

  ChatClientRequestSpec toAskOnce(
      AnswerRunContext run, List<Message> messages, ReceivedReply received) {
    return prompt(run, messages)
        .advisors(spec -> spec.advisors(guard, RUN_BUDGET, received))
        .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false));
  }

  Optional<List<Message>> remind(
      AnswerRunContext run, List<Message> messages, @Nullable ChatResponse reply) {
    return REMINDER.remind(toLookUp(run, messages), reply);
  }

  private ChatClientRequestSpec prompt(AnswerRunContext run, List<Message> messages) {
    return AgentTools.passTo(chatClient.prompt(), tools.getToolCallbacks())
        .messages(messages)
        .options(options.forAnswers())
        .toolContext(run.asToolContext());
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
