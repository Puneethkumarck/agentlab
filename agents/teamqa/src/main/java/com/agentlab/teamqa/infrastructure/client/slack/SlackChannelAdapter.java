package com.agentlab.teamqa.infrastructure.client.slack;

import com.agentlab.teamqa.domain.channel.MessageRef;
import com.agentlab.teamqa.domain.channel.SlackChannel;
import com.agentlab.teamqa.domain.exceptions.SlackCallException;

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
  public void reply(MessageRef message, String text) {
    send(
        "chat.postMessage",
        "",
        () ->
            slack.chatPostMessage(request ->
                request.channel(message.channel()).threadTs(message.thread()).text(text)));
  }

  private static void send(String method, String harmless, Call call) {
    try {
      var response = call.send();
      if (!response.isOk() && !harmless.equals(response.getError())) {
        throw SlackCallException.refused(method, response.getError());
      }
    } catch (IOException | SlackApiException failure) {
      throw SlackCallException.failed(method, failure);
    }
  }
}
