package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.ThreadMessage;

import java.util.List;

public interface SlackChannel {

  List<ThreadMessage> messagesBefore(MessageRef message);

  void showWorking(MessageRef message);

  void clearWorking(MessageRef message);

  void reply(MessageRef message, Reply reply);
}
