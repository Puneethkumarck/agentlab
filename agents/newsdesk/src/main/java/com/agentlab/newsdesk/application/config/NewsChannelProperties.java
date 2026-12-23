package com.agentlab.newsdesk.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("newsdesk.slack")
public record NewsChannelProperties(@DefaultValue("") String channel) {

  public static final String VARIABLE = "NEWSDESK_SLACK_CHANNEL";
  public static final String WITHOUT_SLACK = "--newsdesk.slack.channel=";

  public boolean isMissing() {
    return channel.isBlank();
  }
}
