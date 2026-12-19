package com.agentlab.platform.answer;

import lombok.RequiredArgsConstructor;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;

@RequiredArgsConstructor
public class FinalAnswerReminderAdvisor implements CallAdvisor {

  private final FinalAnswerReminder reminder;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var response = chain.nextCall(request);
    return reminder
        .remind(request.prompt(), response.chatResponse())
        .map(messages -> request.prompt().mutate().messages(messages).build())
        .map(prompt -> chain.copy(this).nextCall(request.mutate().prompt(prompt).build()))
        .orElse(response);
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
