package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.answer.SlackThread;

import java.util.List;
import java.util.Optional;

public interface SlackChannel {

  String agentId();

  SlackThread threadBefore(MessageRef message);

  Optional<Question> question(MessageRef message);

  void showOffer(MessageRef message);

  void showWorking(MessageRef message);

  void clearWorking(MessageRef message);

  String reply(MessageRef message, Reply reply);

  void addPicture(MessageRef message, byte[] png, String description);

  List<String> ownRepliesAfter(MessageRef message);

  String link(String channel, String thread, String reply);

  void announce(String channel, Reply line);
}
