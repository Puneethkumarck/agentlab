package com.agentlab.platform.slack;

import com.google.gson.JsonElement;

public interface SlackListener {

  void accept(JsonElement payload, Runnable acknowledge);

  String notConnectedCode();

  default void starting() {}

  default void connected() {}

  default void stopping() {}

  default void stopped() {}
}
