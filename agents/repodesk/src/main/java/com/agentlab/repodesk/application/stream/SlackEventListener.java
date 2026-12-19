package com.agentlab.repodesk.application.stream;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.application.controller.ErrorCodes;
import com.agentlab.repodesk.application.stream.mapper.MessageEventMapper;
import com.agentlab.repodesk.application.stream.mapper.ReactionEventMapper;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.channel.IncomingMessage;
import com.agentlab.repodesk.domain.channel.JoinHandler;
import com.agentlab.repodesk.domain.channel.MentionHandler;
import com.agentlab.repodesk.domain.channel.MessageHandler;
import com.agentlab.repodesk.domain.channel.OfferHandler;
import com.agentlab.repodesk.domain.exceptions.ModelServerException;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.repodesk.domain.exceptions.ScreeningFailedException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.slack.api.util.json.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;

import org.slf4j.event.Level;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SlackEventListener {

  private static final Gson GSON = GsonFactory.createSnakeCase();

  private final MentionHandler mentions;
  private final MessageHandler messages;
  private final OfferHandler offers;
  private final JoinHandler joins;
  private final MessageEventMapper mapper;
  private final ReactionEventMapper reactions;
  private final ExecutorService slackWork;

  public void accept(JsonElement payload) {
    slackWork.execute(() -> handle(payload));
  }

  private void handle(JsonElement payload) {
    try {
      var event = payload.getAsJsonObject().getAsJsonObject("event");
      switch (event.get("type").getAsString()) {
        case "app_mention" ->
            mentions.handle(message(event)).ifPresent(SlackEventListener::logUnanswered);
        case "message" ->
            messages.handle(message(event)).ifPresent(SlackEventListener::logUnanswered);
        case "reaction_added" ->
            reactions
                .toDomain(GSON.fromJson(event, ReactionEvent.class))
                .flatMap(offers::accept)
                .ifPresent(SlackEventListener::logUnanswered);
        case "member_joined_channel" ->
            joins.handle(event.get("channel").getAsString(), event.get("user").getAsString());
        default -> {}
      }
    } catch (SlackClientException failure) {
      log.error("{} Slack refused a call", ErrorCodes.SLACK_REFUSED, failure);
    } catch (SlackServerException failure) {
      log.error("{} Slack did not answer", ErrorCodes.SLACK_UNAVAILABLE, failure);
    } catch (ScreeningFailedException failure) {
      log.error("{} Not screened", ErrorCodes.SCREENING_FAILED, failure);
    } catch (ModelUnavailableException failure) {
      log.error("{} No answer", ErrorCodes.MODEL_UNAVAILABLE, failure);
    } catch (ModelServerException failure) {
      log.error("{} No answer", ErrorCodes.INTERNAL_ERROR, failure);
    } catch (RuntimeException failure) {
      log.error("{} Slack event not handled", ErrorCodes.INTERNAL_ERROR, failure);
    }
  }

  private IncomingMessage message(JsonObject event) {
    return mapper.toDomain(GSON.fromJson(event, MessageEvent.class));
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
