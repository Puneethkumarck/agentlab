package com.agentlab.teamqa.application.stream;

import com.agentlab.teamqa.application.stream.mapper.MentionEventMapper;
import com.agentlab.teamqa.domain.channel.MentionHandler;
import com.agentlab.teamqa.domain.exceptions.ErrorCodes;
import com.agentlab.teamqa.domain.exceptions.SlackCallException;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.slack.api.util.json.GsonFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.ExecutorService;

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
    var event = payload.getAsJsonObject().getAsJsonObject("event");
    if (APP_MENTION.equals(event.get("type").getAsString())) {
      slackWork.execute(() -> handle(event));
    }
  }

  private void handle(JsonObject event) {
    try {
      handler.handle(mapper.toDomain(GSON.fromJson(event, MentionEvent.class)));
    } catch (SlackCallException failure) {
      log.error("{} Reply failed message={}", ErrorCodes.REPLY_FAILED, event.get("ts"), failure);
    } catch (RuntimeException failure) {
      log.error(
          "{} Mention failed message={}", ErrorCodes.INTERNAL_ERROR, event.get("ts"), failure);
    }
  }
}
