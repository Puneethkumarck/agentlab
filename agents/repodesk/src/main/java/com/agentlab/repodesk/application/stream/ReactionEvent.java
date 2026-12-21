package com.agentlab.repodesk.application.stream;

import org.jspecify.annotations.Nullable;

public record ReactionEvent(String user, String reaction, Item item) {

  public record Item(String type, @Nullable String channel, @Nullable String ts) {}
}
