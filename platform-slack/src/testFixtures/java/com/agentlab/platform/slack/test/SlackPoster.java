package com.agentlab.platform.slack.test;

import com.agentlab.platform.slack.SlackAutoConfiguration;
import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackCommand;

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
  private final String replyAddress;

  private SlackPoster(ConfigurableApplicationContext context, String address, String replyAddress) {
    this.context = context;
    this.calls = context.getBean(SlackCalls.class);
    this.slack = context.getBean(MethodsClient.class);
    this.address = address;
    this.replyAddress = replyAddress;
  }

  public static SlackPoster to(StandInSlack slack) {
    return new SlackPoster(
        new SpringApplicationBuilder(SlackAutoConfiguration.class)
            .web(WebApplicationType.NONE)
            .properties(SlackSettings.of(slack))
            .run(),
        slack.apiUrl() + StandInSlack.UPLOAD,
        slack.apiUrl() + StandInSlack.PRIVATE_REPLY);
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

  public void replyPrivately() {
    calls.replyPrivately(new SlackCommand("/digest", "", "C1", replyAddress), "Not today");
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
