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
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class QuestionReplier {

  private final SlackChannel channel;
  private final AnswerEngine engine;
  private final ReplyWriter writer;

  public void askForAQuestion(MessageRef message) {
    react(message, channel::showWorking);
    post(message, writer.askForAQuestion());
  }

  public AnswerRun reply(MessageRef message, Question question) {
    react(message, channel::showWorking);
    return answer(message, question);
  }

  public Optional<AnswerRun> replyToOffered(MessageRef message) {
    react(message, channel::showWorking);
    var question =
        orReplyWhy(message, () -> channel.question(message)).filter(asked -> !asked.isEmpty());
    if (question.isEmpty()) {
      react(message, channel::clearWorking);
    }
    return question.map(asked -> answer(message, asked));
  }

  private AnswerRun answer(MessageRef message, Question question) {
    var unread = message.isReply() && question.thread() == null;
    var run =
        orReplyWhy(
            message,
            () ->
                engine.answer(
                    unread ? question.inThread(channel.threadBefore(message)) : question));
    post(message, writer.write(run));
    log.info(
        "Replied channel={} message={} run={} outcome={}",
        message.channel(),
        message.timestamp(),
        run.runId(),
        run.outcome());
    return run;
  }

  private <T> T orReplyWhy(MessageRef message, Supplier<T> work) {
    try {
      return work.get();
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
