package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerEngine;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MentionHandler {

  private final SlackChannel channel;
  private final AnswerEngine engine;
  private final ReplyWriter writer;

  public Optional<AnswerRun> handle(Mention mention) {
    if (!mention.isForTheAgent()) {
      return Optional.empty();
    }
    var message = mention.message();
    react(message, channel::showWorking);
    if (mention.question().isEmpty()) {
      post(message, writer.askForAQuestion());
      return Optional.empty();
    }
    var run = answer(message, mention.question());
    post(message, writer.write(run));
    log.info(
        "Replied channel={} message={} run={} outcome={}",
        message.channel(),
        message.timestamp(),
        run.runId(),
        run.outcome());
    return Optional.of(run);
  }

  private AnswerRun answer(MessageRef message, Question question) {
    try {
      return engine.answer(
          message.isReply() ? question.inThread(channel.threadBefore(message)) : question);
    } catch (RuntimeException failure) {
      try {
        post(message, writer.write(failure));
      } catch (SlackClientException | SlackServerException unposted) {
        failure.addSuppressed(unposted);
      }
      throw failure;
    }
  }

  private void post(MessageRef message, Reply reply) {
    channel.reply(message, reply);
    react(message, channel::clearWorking);
  }

  private void react(MessageRef message, Consumer<MessageRef> reaction) {
    try {
      reaction.accept(message);
    } catch (SlackClientException | SlackServerException failure) {
      log.warn(
          "Reaction failed channel={} message={}", message.channel(), message.timestamp(), failure);
    }
  }
}
