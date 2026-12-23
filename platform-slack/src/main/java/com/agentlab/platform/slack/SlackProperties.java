package com.agentlab.platform.slack;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("application.slack")
public record SlackProperties(
    @DefaultValue("https://slack.com/api/") String apiUrl,
    @DefaultValue("") String appToken,
    @DefaultValue("") String botToken,
    @DefaultValue("2s") Duration connectTimeout,
    @DefaultValue("5s") Duration readTimeout,
    @DefaultValue("10s") Duration openTimeout,
    @DefaultValue("5s") Duration checkInterval,
    @DefaultValue("10s") Duration retryDelay,
    @DefaultValue("1s") Duration callRetryDelay,
    @DefaultValue("30s") Duration callRetryMaxWait) {

  public SlackProperties {
    if (appToken.isBlank() != botToken.isBlank()) {
      throw new IllegalArgumentException(
          (appToken.isBlank() ? "SLACK_APP_TOKEN" : "SLACK_BOT_TOKEN")
              + " is missing; set both Slack tokens, or neither to run without Slack");
    }
  }

  public boolean hasTokens() {
    return !appToken.isBlank();
  }

  @Override
  public String toString() {
    return "SlackProperties[apiUrl=" + apiUrl + ", hasTokens=" + hasTokens() + "]";
  }
}
