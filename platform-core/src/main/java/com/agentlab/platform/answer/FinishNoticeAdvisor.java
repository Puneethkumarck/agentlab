package com.agentlab.platform.answer;

import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Locale;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;

@RequiredArgsConstructor
public class FinishNoticeAdvisor implements CallAdvisor {

  private static final String STEP = "Step %d of %d. ";
  private static final String LAST_STEP = "Step %d of %d, the last one. ";

  private final String notice;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    return chain.nextCall(
        RunBudgetAdvisor.runOf(request.prompt())
            .filter(run -> run.stopOutcome().isEmpty())
            .filter(run -> run.budget().nearlyUsed(run.usage()))
            .map(run -> withNotice(request, run))
            .orElse(request));
  }

  @Override
  public String getName() {
    return "finish-notice";
  }

  @Override
  public int getOrder() {
    return ToolCallingAdvisor.DEFAULT_ORDER + 3;
  }

  private ChatClientRequest withNotice(ChatClientRequest request, RunContext run) {
    var step = run.usage().steps() + 1;
    var maxSteps = run.budget().maxSteps();
    var position = String.format(Locale.ROOT, step >= maxSteps ? LAST_STEP : STEP, step, maxSteps);
    var messages = new ArrayList<Message>(request.prompt().getInstructions());
    messages.add(new UserMessage(position + notice));
    return request.mutate().prompt(request.prompt().mutate().messages(messages).build()).build();
  }
}
