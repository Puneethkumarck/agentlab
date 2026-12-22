package com.agentlab.coach.test.eval;

import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.run.TokenUsage;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public record Measured(
    int calls,
    TokenUsage usage,
    BigDecimal costUsd,
    long millis,
    List<String> models,
    List<Map<String, Object>> exchanges) {

  public Measured {
    models = List.copyOf(models);
    exchanges = List.copyOf(exchanges);
  }

  static Measured of(RecordingChatModel.Recording recording, Duration time) {
    return new Measured(
        recording.exchanges().size(),
        recording.usage(),
        recording.cost(),
        time.toMillis(),
        recording.models(),
        recording.exchanges());
  }

  public long tokens() {
    return usage.input() + usage.output() + usage.cacheRead() + usage.cacheWrite();
  }
}
