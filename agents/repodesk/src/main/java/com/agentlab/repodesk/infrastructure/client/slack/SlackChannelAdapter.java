package com.agentlab.repodesk.infrastructure.client.slack;

import com.agentlab.repodesk.domain.answer.SlackThread;
import com.agentlab.repodesk.domain.answer.ThreadMessage;
import com.agentlab.repodesk.domain.answer.Writer;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.channel.SlackChannel;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.SlackApiTextResponse;
import com.slack.api.methods.response.auth.AuthTestResponse;
import com.slack.api.methods.response.conversations.ConversationsRepliesResponse;
import com.slack.api.model.Message;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackChannelAdapter implements SlackChannel {

  static final String WORKING = "hourglass_flowing_sand";
  private static final int SERVER_ERROR = 500;
  private static final int PAGE_SIZE = 200;
  private static final String NO_TEXT = "(a message without text)";
  private static final String ALREADY_THERE = "already_reacted";
  private static final String ALREADY_GONE = "no_reaction";

  private final MethodsClient slack;

  @FunctionalInterface
  private interface Call<T extends SlackApiTextResponse> {
    T send() throws IOException, SlackApiException;
  }

  @Override
  public SlackThread threadBefore(MessageRef message) {
    var agent = send("auth.test", "", () -> slack.authTest(request -> request));
    var earlier = new TreeMap<String, ThreadMessage>();
    var cursor = "";
    do {
      var page = page(message, cursor);
      page.getMessages().stream()
          .filter(found -> found.getTs().compareTo(message.timestamp()) < 0)
          .forEach(found -> earlier.put(found.getTs(), toDomain(found, agent)));
      var next = page.getResponseMetadata();
      cursor = next == null ? "" : Objects.requireNonNullElse(next.getNextCursor(), "");
    } while (!cursor.isEmpty());
    return new SlackThread(agent.getUserId(), List.copyOf(earlier.values()));
  }

  private ConversationsRepliesResponse page(MessageRef message, String cursor) {
    return send(
        "conversations.replies",
        "",
        () ->
            slack.conversationsReplies(request ->
                request
                    .channel(message.channel())
                    .ts(message.thread())
                    .latest(message.timestamp())
                    .limit(PAGE_SIZE)
                    .cursor(cursor.isEmpty() ? null : cursor)));
  }

  private static ThreadMessage toDomain(Message message, AuthTestResponse agent) {
    var text =
        SlackText.plain(Objects.requireNonNullElse(message.getText(), ""), agent.getUserId());
    return new ThreadMessage(writer(message, agent), text.isEmpty() ? NO_TEXT : text);
  }

  private static Writer writer(Message message, AuthTestResponse agent) {
    var user = message.getUser();
    var bot = message.getBotId();
    if (agent.getUserId().equals(user) || (bot != null && bot.equals(agent.getBotId()))) {
      return Writer.AGENT;
    }
    return bot != null || user == null ? Writer.APP : Writer.person(user);
  }

  @Override
  public void showWorking(MessageRef message) {
    send(
        "reactions.add",
        ALREADY_THERE,
        () ->
            slack.reactionsAdd(request ->
                request.channel(message.channel()).timestamp(message.timestamp()).name(WORKING)));
  }

  @Override
  public void clearWorking(MessageRef message) {
    send(
        "reactions.remove",
        ALREADY_GONE,
        () ->
            slack.reactionsRemove(request ->
                request.channel(message.channel()).timestamp(message.timestamp()).name(WORKING)));
  }

  @Override
  public void reply(MessageRef message, Reply reply) {
    send(
        "chat.postMessage",
        "",
        () ->
            slack.chatPostMessage(request ->
                request
                    .channel(message.channel())
                    .threadTs(message.thread())
                    .text(SlackText.of(reply))
                    .parse("none")
                    .unfurlLinks(false)
                    .unfurlMedia(false)));
  }

  private static <T extends SlackApiTextResponse> T send(
      String method, String harmless, Call<T> call) {
    try {
      var response = call.send();
      if (!response.isOk() && !harmless.equals(response.getError())) {
        throw SlackClientException.refused(method, response.getError());
      }
      return response;
    } catch (SlackApiException failure) {
      var status = failure.getResponse().code();
      if (status < SERVER_ERROR) {
        throw SlackClientException.refused(method, "HTTP " + status);
      }
      throw SlackServerException.of(method, failure);
    } catch (IOException failure) {
      throw SlackServerException.of(method, failure);
    }
  }
}
