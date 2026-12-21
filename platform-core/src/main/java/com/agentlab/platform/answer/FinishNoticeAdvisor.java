package com.agentlab.platform.answer;

import com.agentlab.platform.advisor.RunBudgetAdvisor;
import com.agentlab.platform.run.RunContext;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Optional;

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

  private final String firstNotice;
  private final String laterNotice;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    return chain.nextCall(
        RunBudgetAdvisor.runOf(request.prompt())
            .map(run -> withNotices(request, run))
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

  private ChatClientRequest withNotices(ChatClientRequest request, RunContext run) {
    var messages = request.prompt().getInstructions();
    if (run.stopOutcome().isEmpty() && run.budget().nearlyUsed(run.usage())) {
      run.addNotice(messages.size(), notice(run));
    }
    var notices = run.notices();
    if (notices.isEmpty()) {
      return request;
    }
    var withNotices = new ArrayList<Message>();
    for (var sent = 1; sent <= messages.size(); sent++) {
      withNotices.add(messages.get(sent - 1));
      Optional.ofNullable(notices.get(sent)).map(UserMessage::new).ifPresent(withNotices::add);
    }
    return request.mutate().prompt(request.prompt().mutate().messages(withNotices).build()).build();
  }

  private String notice(RunContext run) {
    var last = run.budget().fitsOneMoreStepOnly(run.usage());
    var position =
        String.format(
            Locale.ROOT, last ? LAST_STEP : STEP, run.usage().steps() + 1, run.budget().maxSteps());
    var lookUp = run.notices().isEmpty() && run.budget().fitsALookUp(run.usage());
    return position + (lookUp ? firstNotice : laterNotice);
  }
}
