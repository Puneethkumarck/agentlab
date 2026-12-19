package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.SlackThread;

public interface SlackChannel {

  SlackThread threadBefore(MessageRef message);

  void showWorking(MessageRef message);

  void clearWorking(MessageRef message);

  void reply(MessageRef message, Reply reply);
}
