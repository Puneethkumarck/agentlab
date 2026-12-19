package com.agentlab.teamqa.domain.channel;

import com.agentlab.teamqa.domain.exceptions.ErrorCodes;
import com.agentlab.teamqa.domain.exceptions.SlackCallException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.function.Consumer;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MentionHandler {

  static final String REPLY = "I got your question, but I cannot look anything up yet.";

  private final SlackChannel channel;

  public void handle(Mention mention) {
    if (!mention.isForTheAgent()) {
      return;
    }
    var message = mention.message();
    react(message, channel::showWorking);
    channel.reply(message, REPLY);
    react(message, channel::clearWorking);
    log.info("Replied channel={} message={}", message.channel(), message.timestamp());
  }

  private void react(MessageRef message, Consumer<MessageRef> reaction) {
    try {
      reaction.accept(message);
    } catch (SlackCallException failure) {
      log.warn(
          "{} Reaction failed channel={} message={}",
          ErrorCodes.REACTION_FAILED,
          message.channel(),
          message.timestamp(),
          failure);
    }
  }
}
