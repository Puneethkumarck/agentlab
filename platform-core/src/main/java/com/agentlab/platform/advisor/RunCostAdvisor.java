package com.agentlab.platform.advisor;

import com.agentlab.platform.run.ModelPrices;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.function.Consumer;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;

@RequiredArgsConstructor
public class RunCostAdvisor implements CallAdvisor {

  public static final int ORDER = RunBudgetAdvisor.ORDER + 5;

  private final ModelPrices prices;
  private final Consumer<BigDecimal> spent;

  @Override
  public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
    var run = RunBudgetAdvisor.runOf(request.prompt()).orElse(null);
    if (run == null) {
      return chain.nextCall(request);
    }
    var before = run.calls().size();
    var response = chain.nextCall(request);
    var calls = run.calls();
    spent.accept(prices.cost(calls.subList(before, calls.size())));
    return response;
  }

  @Override
  public String getName() {
    return "run-cost";
  }

  @Override
  public int getOrder() {
    return ORDER;
  }
}
