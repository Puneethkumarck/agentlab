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
import java.util.function.Function;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class QuestionReplier {

  private final SlackChannel channel;
  private final AnswerEngine engine;
  private final ReplyWriter writer;
  private final DeliveryRecorder recorder;
  private final WorkGate gate;
  private final DiagramPoster diagrams;
  private final ChannelTelemetry telemetry;

  public void askForAQuestion(Delivery delivery) {
    showWorking(delivery);
    post(delivery, writer.askForAQuestion(), DeliveryEnd::replied);
  }

  public AnswerRun reply(Delivery delivery, Question question) {
    showWorking(delivery);
    return answer(delivery, question, posted -> telemetry.answered(delivery.message(), posted));
  }

  public AnswerRun replyAfterRestart(Delivery delivery, Question question) {
    showWorking(delivery);
    return answer(delivery, question, _ -> {});
  }

  public Optional<AnswerRun> replyAsItStands(Delivery delivery) {
    showWorking(delivery);
    var message = delivery.message();
    var asked =
        orReplyWhy(delivery, () -> channel.question(message)).filter(text -> !text.isEmpty());
    if (asked.isEmpty()) {
      recorder.finish(delivery, DeliveryEnd.ignored());
      showDone(message);
    }
    return asked.map(text -> answer(delivery, text, _ -> {}));
  }

  public void showDone(MessageRef message) {
    react(message, channel::clearWorking);
  }

  private void showWorking(Delivery delivery) {
    recorder.working(delivery);
    react(delivery.message(), channel::showWorking);
  }

  private AnswerRun answer(Delivery delivery, Question question, Consumer<String> whenPosted) {
    var message = delivery.message();
    var unread = message.isReply() && question.thread() == null;
    var run =
        orReplyWhy(
            delivery,
            () ->
                engine.answer(
                    unread ? question.inThread(channel.threadBefore(message)) : question));
    var posted =
        post(delivery, writer.write(run), reply -> DeliveryEnd.answered(reply, run.runId()));
    whenPosted.accept(posted);
    log.info(
        "Replied channel={} message={} run={} outcome={}",
        message.channel(),
        message.timestamp(),
        run.runId(),
        run.outcome());
    diagrams.follow(message, run);
    return run;
  }

  private <T> T orReplyWhy(Delivery delivery, Supplier<T> work) {
    try {
      return work.get();
    } catch (RuntimeException failure) {
      try {
        post(delivery, writer.write(failure), DeliveryEnd::failed);
      } catch (SlackClientException | SlackServerException unposted) {
        failure.addSuppressed(unposted);
      }
      throw failure;
    }
  }

  private String post(Delivery delivery, Reply reply, Function<String, DeliveryEnd> end) {
    gate.requireOpen();
    var posted = channel.reply(delivery.message(), reply);
    recorder.finish(delivery, end.apply(posted));
    showDone(delivery.message());
    return posted;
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
