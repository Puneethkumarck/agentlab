package com.agentlab.repodesk.application.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("application.slack")
public record SlackProperties(
    String apiUrl,
    String appToken,
    String botToken,
    Duration connectTimeout,
    Duration readTimeout,
    Duration openTimeout,
    Duration checkInterval,
    Duration retryDelay,
    Duration callRetryDelay,
    Duration callRetryMaxWait) {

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
