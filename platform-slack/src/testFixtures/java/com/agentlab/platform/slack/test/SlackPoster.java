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

  private SlackPoster(ConfigurableApplicationContext context) {
    this.context = context;
    this.calls = context.getBean(SlackCalls.class);
    this.slack = context.getBean(MethodsClient.class);
  }

  public static SlackPoster to(StandInSlack slack) {
    return new SlackPoster(
        new SpringApplicationBuilder(SlackAutoConfiguration.class)
            .web(WebApplicationType.NONE)
            .properties(SlackSettings.of(slack))
            .run());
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

  private ChatPostMessageResponse post() throws IOException, SlackApiException {
    return slack.chatPostMessage(request ->
        request.channel("C1").text("Hello").parse("none").unfurlLinks(false).unfurlMedia(false));
  }

  @Override
  public void close() {
    context.close();
  }
}
