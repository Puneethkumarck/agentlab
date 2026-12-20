package com.agentlab.platform.answer;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.Message;

@RequiredArgsConstructor
public class FinalAnswerReminderAdvisor implements CallAdvisor {

  private final FinalAnswerReminder reminder;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var answer = RunAnswer.from(request.prompt());
    var whole =
        answer
            .map(run -> with(request, run.withReminder(request.prompt().getInstructions())))
            .orElse(request);
    var response = chain.nextCall(whole);
    var sent = whole.prompt().getInstructions().size();
    return reminder
        .remind(whole.prompt(), response.chatResponse())
        .map(messages -> {
          answer.ifPresent(run -> run.keepReminder(sent, messages.subList(sent, messages.size())));
          return chain.copy(this).nextCall(with(whole, messages));
        })
        .orElse(response);
  }

  private static ChatClientRequest with(ChatClientRequest request, List<Message> messages) {
    return messages.equals(request.prompt().getInstructions())
        ? request
        : request.mutate().prompt(request.prompt().mutate().messages(messages).build()).build();
  }

  @Override
  public String getName() {
    return "final-answer-reminder";
  }

  @Override
  public int getOrder() {
    return ToolCallingAdvisor.DEFAULT_ORDER + 1;
  }
}
