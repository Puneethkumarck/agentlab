package com.agentlab.teamqa.domain.channel;

import org.jspecify.annotations.Nullable;

public record MessageRef(String channel, String timestamp, @Nullable String parent) {

  public String thread() {
    return parent == null ? timestamp : parent;
  }
}
