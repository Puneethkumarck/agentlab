package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;

import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryHandler {

  private final DeliveryRepository deliveries;
  private final DeliveryRecorder recorder;
  private final WorkGate gate;
  private final MentionHandler mentions;
  private final MessageHandler messages;
  private final QuestionReplier replier;
  private final CapNotice cap;
  private final @Nullable Screener screener;

  public Optional<Delivery> receive(DeliveryKind kind, IncomingMessage incoming) {
    var forTheAgent =
        switch (kind) {
          case MENTION -> incoming.isForTheAgent();
          case MESSAGE -> screener != null && incoming.isToBeScreened();
        };
    var delivery =
        new Delivery(
            incoming.message(),
            kind,
            forTheAgent ? DeliveryStatus.RECEIVED : DeliveryStatus.IGNORED);
    return deliveries.save(delivery) && forTheAgent ? Optional.of(delivery) : Optional.empty();
  }

  public Optional<AnswerRun> handle(Delivery delivery, Question question) {
    return recordingFailure(
        delivery,
        () ->
            switch (delivery.kind()) {
              case MENTION -> underTheCap(delivery, () -> mentions.handle(delivery, question));
              case MESSAGE -> messages.handle(delivery, question);
            });
  }

  public Optional<AnswerRun> answer(Delivery delivery, Question question) {
    return recordingFailure(
        delivery,
        () -> underTheCap(delivery, () -> Optional.of(replier.reply(delivery, question))));
  }

  public Optional<AnswerRun> answerOffered(Delivery delivery) {
    return recordingFailure(delivery, () -> replier.replyAsItStands(delivery));
  }

  private Optional<AnswerRun> underTheCap(Delivery delivery, Supplier<Optional<AnswerRun>> work) {
    return cap.holdsBack(delivery) ? Optional.empty() : work.get();
  }

  private Optional<AnswerRun> recordingFailure(
      Delivery delivery, Supplier<Optional<AnswerRun>> work) {
    try {
      return work.get();
    } catch (RuntimeException failure) {
      if (gate.isClosed()) {
        throw AgentStoppingException.now();
      }
      recorder.finish(delivery, DeliveryEnd.failed());
      throw failure;
    }
  }
}
