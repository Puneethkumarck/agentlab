package com.agentlab.newsdesk.application.config;

import jakarta.validation.constraints.Min;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("newsdesk.slack")
public record NewsChannelProperties(
    @DefaultValue("") String channel,
    @DefaultValue("20") @Min(1) int requestsPerDay,
    @DefaultValue("4") @Min(1) int daysBack) {

  public static final String VARIABLE = "NEWSDESK_SLACK_CHANNEL";
  public static final String WITHOUT_SLACK = "--newsdesk.slack.channel=";

  public boolean isMissing() {
    return channel.isBlank();
  }
}
