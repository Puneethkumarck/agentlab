package com.agentlab.platform.slack;

import com.google.gson.JsonElement;

import java.util.List;
import java.util.function.Consumer;

public interface SlackListener {

  default void accept(JsonElement payload, Runnable acknowledge) {}

  default void command(SlackCommand command, Consumer<String> acknowledge) {}

  default List<String> missingSettings() {
    return List.of();
  }

  String notConnectedCode();

  default void starting() {}

  default void connected() {}

  default void stopping() {}

  default void stopped() {}
}
