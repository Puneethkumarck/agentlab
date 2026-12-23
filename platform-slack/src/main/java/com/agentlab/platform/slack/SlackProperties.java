package com.agentlab.platform.slack;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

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
    @DefaultValue("30s") Duration callRetryMaxWait,
    @DefaultValue("false") boolean optional,
    @DefaultValue("") String variablePrefix) {

  public SlackProperties {
    var missing = missing(variablePrefix, appToken, botToken);
    if (!optional && missing.size() == 1) {
      throw new IllegalArgumentException(
          missing.getFirst()
              + " is missing; set both Slack tokens, or neither to run without Slack");
    }
  }

  public List<String> missingTokens() {
    return missing(variablePrefix, appToken, botToken);
  }

  public boolean hasTokens() {
    return missingTokens().isEmpty();
  }

  private static List<String> missing(String prefix, String appToken, String botToken) {
    var missing = new ArrayList<String>();
    if (appToken.isBlank()) {
      missing.add(prefix + "SLACK_APP_TOKEN");
    }
    if (botToken.isBlank()) {
      missing.add(prefix + "SLACK_BOT_TOKEN");
    }
    return List.copyOf(missing);
  }

  @Override
  public String toString() {
    return "SlackProperties[apiUrl=" + apiUrl + ", hasTokens=" + hasTokens() + "]";
  }
}
