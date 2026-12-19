package com.agentlab.repodesk.domain.channel;

public interface SlackChannel {

  void showWorking(MessageRef message);

  void clearWorking(MessageRef message);

  void reply(MessageRef message, String text);
}
