package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.advisor.RunBudgetAdvisor;

import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.model.ChatResponse;

final class ReceivedReply implements CallAdvisor {

  private static final int BELOW_THE_BUDGET = RunBudgetAdvisor.ORDER + 1;

  private final Optional<LateReply> kept;
  private @Nullable ChatResponse received;

  ReceivedReply(Optional<LateReply> kept) {
    this.kept = kept;
  }

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var response =
        kept.map(late ->
                ChatClientResponse.builder()
                    .chatResponse(late.toResponse())
                    .context(request.context())
                    .build())
            .orElseGet(() -> chain.nextCall(request));
    received = response.chatResponse();
    return response;
  }

  Optional<LateReply> toKeep() {
    return Optional.ofNullable(received).map(LateReply::of);
  }

  @Override
  public String getName() {
    return "received-reply";
  }

  @Override
  public int getOrder() {
    return BELOW_THE_BUDGET;
  }
}
