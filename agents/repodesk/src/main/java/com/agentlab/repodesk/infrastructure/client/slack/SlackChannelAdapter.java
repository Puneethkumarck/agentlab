package com.agentlab.repodesk.infrastructure.client.slack;

import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Reply;
import com.agentlab.repodesk.domain.channel.SlackChannel;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.SlackApiTextResponse;
import lombok.RequiredArgsConstructor;

import java.io.IOException;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SlackChannelAdapter implements SlackChannel {

  static final String WORKING = "hourglass_flowing_sand";
  private static final int SERVER_ERROR = 500;
  private static final String ALREADY_THERE = "already_reacted";
  private static final String ALREADY_GONE = "no_reaction";

  private final MethodsClient slack;

  @FunctionalInterface
  private interface Call {
    SlackApiTextResponse send() throws IOException, SlackApiException;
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

  private static void send(String method, String harmless, Call call) {
    try {
      var response = call.send();
      if (!response.isOk() && !harmless.equals(response.getError())) {
        throw SlackClientException.refused(method, response.getError());
      }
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
