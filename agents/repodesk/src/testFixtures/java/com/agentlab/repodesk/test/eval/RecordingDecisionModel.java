package com.agentlab.repodesk.test.eval;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.decision.DecisionPrompt;
import org.springframework.ai.decision.DecisionResponse;

final class RecordingDecisionModel implements DecisionModel {

  private final DecisionModel delegate;
  private @Nullable DecisionResponse last;

  RecordingDecisionModel(DecisionModel delegate) {
    this.delegate = delegate;
  }

  @Override
  public DecisionResponse call(DecisionPrompt prompt) {
    var response = delegate.call(prompt);
    last = response;
    return response;
  }

  void reset() {
    last = null;
  }

  @Nullable DecisionResponse last() {
    return last;
  }
}
