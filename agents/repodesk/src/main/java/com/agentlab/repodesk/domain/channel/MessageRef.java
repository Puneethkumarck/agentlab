package com.agentlab.repodesk.domain.channel;

import org.jspecify.annotations.Nullable;

public record MessageRef(String channel, String timestamp, @Nullable String parent) {

  public boolean isReply() {
    return parent != null && !parent.equals(timestamp);
  }

  public String thread() {
    return parent == null ? timestamp : parent;
  }
}
