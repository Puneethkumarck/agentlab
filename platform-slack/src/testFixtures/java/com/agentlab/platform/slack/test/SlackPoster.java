package com.agentlab.platform.slack.test;

import com.agentlab.platform.slack.SlackAutoConfiguration;
import com.agentlab.platform.slack.SlackCalls;

import com.slack.api.methods.MethodsClient;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.response.chat.ChatPostMessageResponse;

import java.io.IOException;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

public final class SlackPoster implements AutoCloseable {

  public static final SlackAction POSTED = SlackAction.announced("C1", "Hello");

  private final ConfigurableApplicationContext context;
  private final SlackCalls calls;
  private final MethodsClient slack;
  private final String address;

  private SlackPoster(ConfigurableApplicationContext context, String address) {
    this.context = context;
    this.calls = context.getBean(SlackCalls.class);
    this.slack = context.getBean(MethodsClient.class);
    this.address = address;
  }

  public static SlackPoster to(StandInSlack slack) {
    return new SlackPoster(
        new SpringApplicationBuilder(SlackAutoConfiguration.class)
            .web(WebApplicationType.NONE)
            .properties(SlackSettings.of(slack))
            .run(),
        slack.apiUrl() + StandInSlack.UPLOAD);
  }

  public void postOnce() {
    calls.once(StandInSlack.POST_MESSAGE, "", this::post);
  }

  public void postRetried() {
    calls.retried(StandInSlack.POST_MESSAGE, "", this::post);
  }

  public void postRetriedWhenNotTaken() {
    calls.retriedWhenNotTaken(StandInSlack.POST_MESSAGE, "", this::post);
  }

  public void upload() {
    calls.upload(address, new byte[] {1});
  }

  private ChatPostMessageResponse post() throws IOException, SlackApiException {
    return slack.chatPostMessage(request ->
        request.channel("C1").text("Hello").parse("none").unfurlLinks(false).unfurlMedia(false));
  }

  @Override
  public void close() {
    context.close();
  }
}
