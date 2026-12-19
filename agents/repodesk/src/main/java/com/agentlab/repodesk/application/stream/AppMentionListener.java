package com.agentlab.repodesk.application.stream;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.application.controller.ErrorCodes;
import com.agentlab.repodesk.application.stream.mapper.MentionEventMapper;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.channel.MentionHandler;
import com.agentlab.repodesk.domain.exceptions.ModelServerException;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.slack.api.util.json.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;

import org.slf4j.event.Level;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AppMentionListener {

  private static final String APP_MENTION = "app_mention";
  private static final Gson GSON = GsonFactory.createSnakeCase();

  private final MentionHandler handler;
  private final MentionEventMapper mapper;
  private final ExecutorService slackWork;

  public void accept(JsonElement payload) {
    slackWork.execute(() -> handle(payload));
  }

  private void handle(JsonElement payload) {
    try {
      var event = payload.getAsJsonObject().getAsJsonObject("event");
      if (APP_MENTION.equals(event.get("type").getAsString())) {
        handler
            .handle(mapper.toDomain(GSON.fromJson(event, MentionEvent.class)))
            .ifPresent(AppMentionListener::logUnanswered);
      }
    } catch (SlackClientException failure) {
      log.error("{} Slack refused a call", ErrorCodes.SLACK_REFUSED, failure);
    } catch (SlackServerException failure) {
      log.error("{} Slack did not answer", ErrorCodes.SLACK_UNAVAILABLE, failure);
    } catch (ModelUnavailableException failure) {
      log.error("{} No answer", ErrorCodes.MODEL_UNAVAILABLE, failure);
    } catch (ModelServerException failure) {
      log.error("{} No answer", ErrorCodes.INTERNAL_ERROR, failure);
    } catch (RuntimeException failure) {
      log.error("{} Slack event not handled", ErrorCodes.INTERNAL_ERROR, failure);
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
