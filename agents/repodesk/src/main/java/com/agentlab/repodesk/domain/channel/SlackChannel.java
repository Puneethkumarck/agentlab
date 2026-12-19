package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;

import java.util.Optional;

public interface SlackChannel {

  String agentId();

  SlackThread threadBefore(MessageRef message);

  Optional<Question> question(MessageRef message);

  void showOffer(MessageRef message);

  void showWorking(MessageRef message);

  void clearWorking(MessageRef message);

  void reply(MessageRef message, Reply reply);

  void announce(String channel, Reply line);
}
