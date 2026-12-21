package com.agentlab.repodesk.application.stream;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.application.controller.ErrorCodes;
import com.agentlab.repodesk.application.stream.mapper.MessageEventMapper;
import com.agentlab.repodesk.application.stream.mapper.ReactionEventMapper;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.channel.Delivery;
import com.agentlab.repodesk.domain.channel.DeliveryHandler;
import com.agentlab.repodesk.domain.channel.DeliveryKind;
import com.agentlab.repodesk.domain.channel.JoinHandler;
import com.agentlab.repodesk.domain.channel.OfferHandler;
import com.agentlab.repodesk.domain.channel.PickUpHandler;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.channel.WorkGate;
import com.agentlab.repodesk.domain.exceptions.AgentStoppingException;
import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
import com.agentlab.repodesk.domain.exceptions.ModelServerException;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.repodesk.domain.exceptions.ScreeningFailedException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.domain.feedback.FeedbackHandler;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.slack.api.util.json.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;

import org.slf4j.event.Level;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlackEventListener {

  private static final Gson GSON = GsonFactory.createSnakeCase();

  private static final Runnable NOTHING = () -> {};

  private final DeliveryHandler deliveries;
  private final OfferHandler offers;
  private final PickUpHandler pickUps;
  private final JoinHandler joins;
  private final FeedbackHandler feedback;
  private final WorkGate gate;
  private final MessageEventMapper mapper;
  private final ReactionEventMapper reactions;
  private final ExecutorService slackWork;

  public void accept(JsonElement payload, Runnable acknowledge) {
    if (gate.isClosed()) {
      return;
    }
    Runnable work;
    try {
      work = save(payload.getAsJsonObject().getAsJsonObject("event"));
    } catch (DatabaseUnavailableException | SlackClientException | SlackServerException failure) {
      logFailure(failure);
      return;
    } catch (RuntimeException failure) {
      logFailure(failure);
      work = NOTHING;
    }
    try {
      acknowledge.run();
    } catch (RuntimeException failure) {
      log.warn("An event was not acknowledged, and is worked on all the same", failure);
    }
    execute(work);
  }

  public List<Delivery> unfinished() {
    return pickUps.unfinished();
  }

  public void pickUp(List<Delivery> unfinished) {
    execute(() ->
        unfinished.stream()
            .filter(this::isToBeResumed)
            .toList()
            .forEach(delivery ->
                execute(
                    () -> pickUps.resume(delivery).ifPresent(SlackEventListener::logUnanswered))));
  }

  private Runnable save(JsonObject event) {
    return switch (event.get("type").getAsString()) {
      case "app_mention" -> receive(DeliveryKind.MENTION, event);
      case "message" -> receive(DeliveryKind.MESSAGE, event);
      case "reaction_added" ->
          reactions
              .toDomain(GSON.fromJson(event, ReactionEvent.class))
              .flatMap(this::react)
              .<Runnable>map(offer ->
                  () ->
                      deliveries.answerOffered(offer).ifPresent(SlackEventListener::logUnanswered))
              .orElse(NOTHING);
      case "reaction_removed" -> {
        reactions.toDomain(GSON.fromJson(event, ReactionEvent.class)).ifPresent(feedback::remove);
        yield NOTHING;
      }
      case "member_joined_channel" -> {
        var channel = event.get("channel").getAsString();
        var user = event.get("user").getAsString();
        yield () -> joins.handle(channel, user);
      }
      default -> NOTHING;
    };
  }

  private Optional<Delivery> react(Reaction reaction) {
    if (reaction.isOffer()) {
      return offers.accept(reaction);
    }
    feedback.add(reaction);
    return Optional.empty();
  }

  private Runnable receive(DeliveryKind kind, JsonObject event) {
    var incoming = mapper.toDomain(GSON.fromJson(event, MessageEvent.class));
    return deliveries
        .receive(kind, incoming)
        .<Runnable>map(delivery ->
            () ->
                deliveries
                    .handle(delivery, incoming.question())
                    .ifPresent(SlackEventListener::logUnanswered))
        .orElse(NOTHING);
  }

  private boolean isToBeResumed(Delivery delivery) {
    try {
      return !pickUps.isAlreadyAnswered(delivery);
    } catch (RuntimeException failure) {
      logFailure(failure);
      return false;
    }
  }

  private void execute(Runnable work) {
    slackWork.execute(() -> {
      try {
        work.run();
      } catch (RuntimeException failure) {
        logFailure(failure);
      }
    });
  }

  private static void logFailure(RuntimeException failure) {
    switch (failure) {
      case AgentStoppingException stopping -> log.info(stopping.getMessage());
      case DatabaseUnavailableException _ ->
          log.error("{} Postgres did not answer", ErrorCodes.DATABASE_UNAVAILABLE, failure);
      case SlackClientException _ ->
          log.error("{} Slack refused a call", ErrorCodes.SLACK_REFUSED, failure);
      case SlackServerException _ ->
          log.error("{} Slack did not answer", ErrorCodes.SLACK_UNAVAILABLE, failure);
      case ScreeningFailedException _ ->
          log.error("{} Not screened", ErrorCodes.SCREENING_FAILED, failure);
      case ModelUnavailableException _ ->
          log.error("{} No answer", ErrorCodes.MODEL_UNAVAILABLE, failure);
      case ModelServerException _ -> log.error("{} No answer", ErrorCodes.INTERNAL_ERROR, failure);
      default -> log.error("{} Slack event not handled", ErrorCodes.INTERNAL_ERROR, failure);
    }
  }

  private static void logUnanswered(AnswerRun run) {
    if (run instanceof AnswerRun.Unread) {
      log.warn("{} Run {} ended {}", ErrorCodes.GITHUB_UNREAD, run.runId(), run.outcome());
      return;
    }
    ErrorCodes.CODES
        .of(run.outcome())
        .ifPresent(code ->
            log.atLevel(run.outcome() == RunOutcome.NOT_FOUND ? Level.INFO : Level.WARN)
                .log("{} Run {} ended {}", code, run.runId(), run.outcome()));
  }
}
