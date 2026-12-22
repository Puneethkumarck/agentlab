package com.agentlab.coach.domain.session;

import org.jspecify.annotations.Nullable;

public record LearnerMessage(String text, @Nullable String material) {

  public LearnerMessage {
    material = material == null || material.isBlank() ? null : material;
  }

  public String everything() {
    return material == null ? text : text + "\n" + material;
  }
}
